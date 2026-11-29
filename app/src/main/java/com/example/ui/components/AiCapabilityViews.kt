package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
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
import com.example.data.api.GoogleMapsDataService
import com.example.data.model.GoogleMapCardData
import com.example.data.model.SearchCitation
import com.example.data.model.ScheduleCardData
import com.example.data.model.ScheduleTaskItem
import com.example.ui.theme.*
import kotlinx.coroutines.launch

/**
 * Renders real-time Google Search citations & fact-check sources.
 */
@Composable
fun SearchCitationsBubble(
    citations: List<SearchCitation>,
    modifier: Modifier = Modifier
) {
    if (citations.isEmpty()) return
    val context = LocalContext.current
    var isExpanded by remember { mutableStateOf(false) }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .border(1.dp, NeonCyan.copy(alpha = 0.4f), RoundedCornerShape(12.dp)),
        color = CyberDarkSurface.copy(alpha = 0.95f)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { isExpanded = !isExpanded },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Public,
                        contentDescription = "Google Search",
                        tint = NeonCyan,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "🌐 LIVE GOOGLE SEARCH GROUNDING",
                        color = NeonCyan,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }

                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = NeonEmerald.copy(alpha = 0.15f),
                    border = BorderStroke(0.5.dp, NeonEmerald)
                ) {
                    Text(
                        text = "${citations.size} SOURCES",
                        color = NeonEmerald,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            AnimatedVisibility(
                visible = isExpanded,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Real-time fact checks & news verified via Google Search results:",
                        color = CyberTextMuted,
                        fontSize = 10.sp
                    )

                    citations.forEachIndexed { index, citation ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    if (citation.url.isNotBlank()) {
                                        try {
                                            val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse(citation.url)).apply {
                                                flags = Intent.FLAG_ACTIVITY_NEW_TASK
                                            }
                                            context.startActivity(browserIntent)
                                        } catch (e: Exception) {
                                            Toast.makeText(context, "Could not open link", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                },
                            color = CyberCardSurface,
                            border = BorderStroke(0.5.dp, CyberCardBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${index + 1}. ${citation.title.ifBlank { citation.url }}",
                                        color = CyberTextPrimary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (citation.url.isNotBlank()) {
                                        Text(
                                            text = citation.url,
                                            color = CyberTextMuted,
                                            fontSize = 9.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            fontFamily = FontFamily.Monospace
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                    contentDescription = "Open Source",
                                    tint = NeonCyan,
                                    modifier = Modifier.size(14.dp)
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
 * Renders real-time Google Map data cards with routes, places, and directions.
 */
@Composable
fun GoogleMapBubbleCard(
    mapData: GoogleMapCardData,
    onOpenInCyberMap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showSteps by remember { mutableStateOf(false) }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, NeonAmber.copy(alpha = 0.6f), RoundedCornerShape(14.dp)),
        color = CyberDarkSurface
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (mapData.type == "ROUTE") Icons.Default.DirectionsCar else Icons.Default.Place,
                        contentDescription = "Map",
                        tint = NeonAmber,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (mapData.type == "ROUTE") "🗺️ GOOGLE MAPS ROUTE" else "📍 GOOGLE MAPS PLACE",
                        color = NeonAmber,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }

                if (mapData.rating != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(Icons.Default.Star, contentDescription = null, tint = NeonAmber, modifier = Modifier.size(12.dp))
                        Text(
                            text = String.format("%.1f", mapData.rating),
                            color = NeonAmber,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Title & Subtitle
            Text(
                text = mapData.title,
                color = CyberTextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            if (mapData.subtitle.isNotBlank()) {
                Text(
                    text = mapData.subtitle,
                    color = CyberTextSecondary,
                    fontSize = 11.sp
                )
            }
            if (!mapData.address.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = mapData.address,
                    color = CyberTextMuted,
                    fontSize = 10.sp
                )
            }

            // Route metrics
            if (mapData.type == "ROUTE" && (mapData.distance != null || mapData.duration != null)) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (mapData.distance != null) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = CyberCardSurface,
                            border = BorderStroke(0.5.dp, CyberCardBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Default.Navigation, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(12.dp))
                                Text(text = mapData.distance, color = NeonCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    if (mapData.duration != null) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = CyberCardSurface,
                            border = BorderStroke(0.5.dp, CyberCardBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Default.Timer, contentDescription = null, tint = NeonEmerald, modifier = Modifier.size(12.dp))
                                Text(text = mapData.duration, color = NeonEmerald, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Steps toggle if available
            if (mapData.steps.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showSteps = !showSteps },
                    shape = RoundedCornerShape(6.dp),
                    color = CyberCardSurface
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (showSteps) "Hide Step Directions" else "Show ${mapData.steps.size} Turn Directions",
                            color = CyberTextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Icon(
                            imageVector = if (showSteps) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                            contentDescription = null,
                            tint = CyberTextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                AnimatedVisibility(visible = showSteps) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        mapData.steps.forEachIndexed { i, step ->
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "${i + 1}.",
                                    color = NeonAmber,
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = step,
                                    color = CyberTextPrimary,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Action Buttons: Open in Google Maps & View in App Map
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        GoogleMapsDataService.openGoogleMaps(context, mapData.googleMapsUrl)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NeonAmber,
                        contentColor = CyberBlack
                    ),
                    contentPadding = PaddingValues(horizontal = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.OpenInBrowser,
                        contentDescription = "Google Maps",
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Google Maps",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedButton(
                    onClick = onOpenInCyberMap,
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = NeonCyan
                    ),
                    border = BorderStroke(1.dp, NeonCyan),
                    contentPadding = PaddingValues(horizontal = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Explore,
                        contentDescription = "In-App Map",
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "In-App Map",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

/**
 * Renders an AI-generated or edited image with prompt, edit action, and save button.
 */
@Composable
fun AiGeneratedImageBubble(
    imageBase64: String,
    caption: String?,
    onEditImage: () -> Unit,
    onSaveImage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bitmap = remember(imageBase64) {
        GeminiImageService.base64ToBitmap(imageBase64)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, NeonPurple.copy(alpha = 0.7f), RoundedCornerShape(16.dp)),
        color = CyberDarkSurface
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            // Header badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = "AI Image",
                        tint = NeonPurple,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "🎨 GEMINI FLASH IMAGE",
                        color = NeonPurple,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }

                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = NeonEmerald.copy(alpha = 0.15f),
                    border = BorderStroke(0.5.dp, NeonEmerald)
                ) {
                    Text(
                        text = "HIGH VOLUME SPEED",
                        color = NeonEmerald,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // The rendered image
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = caption ?: "AI Generated Image",
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 180.dp, max = 320.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .border(1.dp, CyberCardBorder, RoundedCornerShape(10.dp)),
                    contentScale = ContentScale.Fit
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .background(CyberCardSurface, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = NeonPurple)
                }
            }

            if (!caption.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = caption,
                    color = CyberTextSecondary,
                    fontSize = 11.sp,
                    lineHeight = 15.sp
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Action Row: Edit Image from Text Prompt, Save to Gallery
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onEditImage,
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonCyan),
                    border = BorderStroke(1.dp, NeonCyan),
                    contentPadding = PaddingValues(horizontal = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Edit Image",
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "✏️ Edit with Prompt",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Button(
                    onClick = onSaveImage,
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NeonEmerald,
                        contentColor = CyberBlack
                    ),
                    contentPadding = PaddingValues(horizontal = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.SaveAlt,
                        contentDescription = "Save Image",
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "💾 Save to Gallery",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

/**
 * Full Quantum Image Studio Dialog for creating and iteratively editing images.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuantumImageStudioDialog(
    stagedImageBase64: String?,
    isGenerating: Boolean,
    onDismiss: () -> Unit,
    onGenerate: (prompt: String, aspectRatio: String, highQuality: Boolean) -> Unit,
    onEdit: (base64: String, prompt: String, aspectRatio: String) -> Unit,
    onClearStaged: () -> Unit
) {
    var promptInput by remember { mutableStateOf("") }
    var selectedAspectRatio by remember { mutableStateOf("1:1") }
    var isHighQuality by remember { mutableStateOf(true) }

    val aspectRatios = listOf("1:1", "16:9", "9:16", "4:3")
    val stagedBitmap = remember(stagedImageBase64) {
        if (stagedImageBase64 != null) GeminiImageService.base64ToBitmap(stagedImageBase64) else null
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .border(1.5.dp, NeonPurple, RoundedCornerShape(20.dp)),
            color = CyberBlack
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            modifier = Modifier.size(36.dp),
                            shape = CircleShape,
                            color = NeonPurple.copy(alpha = 0.2f),
                            border = BorderStroke(1.dp, NeonPurple)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = NeonPurple,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Column {
                            Text(
                                text = if (stagedImageBase64 != null) "IMAGE EDIT STUDIO" else "QUANTUM IMAGE CREATOR",
                                color = NeonPurple,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                text = "Optimized for speed & high volume",
                                color = CyberTextSecondary,
                                fontSize = 10.sp
                            )
                        }
                    }

                    IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = CyberTextSecondary)
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // If editing existing image
                if (stagedBitmap != null && stagedImageBase64 != null) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, CyberCardBorder, RoundedCornerShape(12.dp)),
                        color = CyberDarkSurface
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "📸 Original Image Staged for Editing:",
                                    color = NeonCyan,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Clear",
                                    color = NeonCoral,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.clickable { onClearStaged() }
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Image(
                                bitmap = stagedBitmap.asImageBitmap(),
                                contentDescription = "Staged Image",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(140.dp)
                                    .clip(RoundedCornerShape(8.dp)),
                                contentScale = ContentScale.Fit
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }

                // Quick Capability Shortcuts
                Text(
                    text = "⚡ CAPABILITY SHORTCUTS:",
                    color = CyberTextSecondary,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
                Spacer(modifier = Modifier.height(4.dp))
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    item {
                        Surface(
                            onClick = { promptInput = "change clothes to tailored bespoke navy tuxedo with silk lapels" },
                            shape = RoundedCornerShape(6.dp),
                            color = CyberCardSurface,
                            border = BorderStroke(1.dp, NeonPurple.copy(alpha = 0.5f))
                        ) {
                            Text("👔 Change Clothes", color = NeonPurple, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                        }
                    }
                    item {
                        Surface(
                            onClick = { promptInput = "change background to Paris golden hour sunset rooftop with Eiffel Tower view" },
                            shape = RoundedCornerShape(6.dp),
                            color = CyberCardSurface,
                            border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.5f))
                        ) {
                            Text("🌄 Change Background", color = NeonCyan, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                        }
                    }
                    item {
                        Surface(
                            onClick = { promptInput = "wear luxury red satin haute couture evening gown with realistic draping" },
                            shape = RoundedCornerShape(6.dp),
                            color = CyberCardSurface,
                            border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.5f))
                        ) {
                            Text("👗 Virtual Try-On", color = NeonEmerald, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Prompt Input
                OutlinedTextField(
                    value = promptInput,
                    onValueChange = { promptInput = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ai_image_prompt_field"),
                    placeholder = {
                        Text(
                            text = if (stagedImageBase64 != null)
                                "Describe what to edit (e.g. add neon sunglasses, change background to cyberpunk city)..."
                            else
                                "Describe image to generate (e.g. futuristic rover on Mars at sunset, 4k ultra detailed)...",
                            color = CyberTextMuted,
                            fontSize = 12.sp
                        )
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = CyberTextPrimary,
                        unfocusedTextColor = CyberTextPrimary,
                        focusedBorderColor = NeonPurple,
                        unfocusedBorderColor = CyberCardBorder,
                        focusedContainerColor = CyberCardSurface,
                        unfocusedContainerColor = CyberCardSurface
                    ),
                    shape = RoundedCornerShape(12.dp),
                    minLines = 3,
                    maxLines = 4
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Aspect Ratio Selector
                Text(
                    text = "Aspect Ratio:",
                    color = CyberTextSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(aspectRatios) { ratio ->
                        val isSelected = ratio == selectedAspectRatio
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { selectedAspectRatio = ratio },
                            color = if (isSelected) NeonPurple.copy(alpha = 0.25f) else CyberCardSurface,
                            border = BorderStroke(1.dp, if (isSelected) NeonPurple else CyberCardBorder)
                        ) {
                            Text(
                                text = ratio,
                                color = if (isSelected) NeonPurple else CyberTextSecondary,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // High Quality vs Turbo Speed Switch
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(CyberCardSurface)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = if (isHighQuality) "Ultra-HD Preview Model (3.1)" else "Turbo Speed & High Volume (2.5 Flash)",
                            color = if (isHighQuality) NeonAmber else NeonEmerald,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isHighQuality) "Maximum detail and resolution" else "Optimized for speed & continuous iteration",
                            color = CyberTextMuted,
                            fontSize = 9.sp
                        )
                    }

                    Switch(
                        checked = isHighQuality,
                        onCheckedChange = { isHighQuality = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = CyberBlack,
                            checkedTrackColor = NeonAmber,
                            uncheckedThumbColor = CyberTextSecondary,
                            uncheckedTrackColor = CyberDarkSurface
                        )
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Action Button
                Button(
                    onClick = {
                        if (promptInput.isNotBlank()) {
                            if (stagedImageBase64 != null) {
                                onEdit(stagedImageBase64, promptInput.trim(), selectedAspectRatio)
                            } else {
                                onGenerate(promptInput.trim(), selectedAspectRatio, isHighQuality)
                            }
                            onDismiss()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("ai_image_execute_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NeonPurple,
                        contentColor = CyberBlack
                    ),
                    enabled = !isGenerating && promptInput.isNotBlank()
                ) {
                    if (isGenerating) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = CyberBlack,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Synthesizing Image...",
                            fontWeight = FontWeight.Bold
                        )
                    } else {
                        Icon(
                            imageVector = if (stagedImageBase64 != null) Icons.Default.Edit else Icons.Default.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (stagedImageBase64 != null) "✨ Apply Image Edit" else "🚀 Generate Image",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }
    }
}

/**
 * Renders an interactive Personal Schedule & Routine Card for Master Abhishek.
 */
@Composable
fun PersonalScheduleCard(
    scheduleData: ScheduleCardData,
    onToggleTask: (taskId: Long, isCompleted: Boolean) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .border(
                1.dp,
                if (scheduleData.isDayOff) NeonEmerald.copy(alpha = 0.6f) else NeonCyan.copy(alpha = 0.6f),
                RoundedCornerShape(16.dp)
            ),
        color = CyberDarkSurface
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (scheduleData.isDayOff) "🌴" else "📅",
                        fontSize = 18.sp
                    )
                    Column {
                        Text(
                            text = scheduleData.title,
                            color = if (scheduleData.isDayOff) NeonEmerald else NeonCyan,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = scheduleData.dateString,
                            color = CyberTextMuted,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (scheduleData.isDayOff) NeonEmerald.copy(alpha = 0.15f) else NeonCyan.copy(alpha = 0.15f),
                    border = BorderStroke(
                        0.5.dp,
                        if (scheduleData.isDayOff) NeonEmerald else NeonCyan
                    )
                ) {
                    Text(
                        text = if (scheduleData.isDayOff) "WEAKOFF / DAY-OFF" else "ACTIVE ROUTINE",
                        color = if (scheduleData.isDayOff) NeonEmerald else NeonCyan,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Tasks list
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                scheduleData.tasks.forEach { task ->
                    var isDone by remember(task.id, task.isCompleted) { mutableStateOf(task.isCompleted) }

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                isDone = !isDone
                                onToggleTask(task.id, isDone)
                            },
                        color = if (isDone) CyberCardSurface.copy(alpha = 0.5f) else CyberCardSurface,
                        border = BorderStroke(
                            0.5.dp,
                            if (isDone) CyberTextMuted.copy(alpha = 0.3f) else CyberCardBorder
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                // Category Icon
                                val categoryIcon = when (task.category.uppercase()) {
                                    "WORKOUT" -> "🏋️"
                                    "DEEP_WORK", "CODING", "PROJECT" -> "💻"
                                    "MEETING" -> "👥"
                                    "MEAL", "BREAKFAST", "LUNCH", "DINNER" -> "🍱"
                                    "LEISURE", "RELAX" -> "🎮"
                                    "STUDY", "READING" -> "📚"
                                    "SLEEP", "REST" -> "🌙"
                                    else -> "⚡"
                                }
                                Text(text = categoryIcon, fontSize = 14.sp)

                                Column {
                                    Text(
                                        text = task.title,
                                        color = if (isDone) CyberTextMuted else CyberTextPrimary,
                                        fontSize = 12.sp,
                                        fontWeight = if (isDone) FontWeight.Normal else FontWeight.SemiBold,
                                        textDecoration = if (isDone) androidx.compose.ui.text.style.TextDecoration.LineThrough else null
                                    )
                                    Text(
                                        text = task.timeSlot,
                                        color = if (isDone) CyberTextMuted.copy(alpha = 0.7f) else NeonAmber,
                                        fontSize = 10.sp,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }
                            }

                            Checkbox(
                                checked = isDone,
                                onCheckedChange = { checked ->
                                    isDone = checked
                                    onToggleTask(task.id, checked)
                                },
                                modifier = Modifier.size(24.dp),
                                colors = CheckboxDefaults.colors(
                                    checkedColor = NeonEmerald,
                                    checkmarkColor = CyberBlack,
                                    uncheckedColor = CyberTextMuted
                                )
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Footer assurance
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "🤖 INSHAKE Personal Servant Memory Sync",
                    color = CyberTextMuted,
                    fontSize = 9.sp,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    text = "✅ 24/7 ACTIVE",
                    color = NeonEmerald,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
            }
        }
    }
}
