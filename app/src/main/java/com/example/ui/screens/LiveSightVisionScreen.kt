package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.example.ui.components.GeminiLiveDuplexHudDialog
import com.example.system.live.GeminiLiveDuplexEngine

@Composable
fun LiveSightVisionScreen(
    viewModel: InshakeViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val duplexEngine = remember { GeminiLiveDuplexEngine.getInstance(context) }
    val selectedBitmap by viewModel.selectedVisionBitmap.collectAsState()
    val analysisResult by viewModel.visionAnalysisResult.collectAsState()
    val isAnalyzing by viewModel.isAnalyzingVision.collectAsState()
    val selectedVisionMode by viewModel.selectedVisionMode.collectAsState()
    val spatialArBoxes by viewModel.spatialArBoxes.collectAsState()
    val targetOcrLanguage by viewModel.targetOcrLanguage.collectAsState()
    val ocrTranslationResult by viewModel.ocrTranslationResult.collectAsState()

    var customPromptInput by remember { mutableStateOf("") }
    var showLiveDuplexHud by remember { mutableStateOf(false) }

    // Camera Capture Launcher
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            duplexEngine.onNewCameraSightFrame(bitmap)
            viewModel.analyzeImageWithGemini(bitmap, selectedVisionMode, customPromptInput)
        }
    }

    // Gallery / File Image Picker Launcher
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            try {
                val inputStream = context.contentResolver.openInputStream(it)
                val bitmap = BitmapFactory.decodeStream(inputStream)
                inputStream?.close()
                if (bitmap != null) {
                    duplexEngine.onNewCameraSightFrame(bitmap)
                    viewModel.analyzeImageWithGemini(bitmap, selectedVisionMode, customPromptInput)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(CyberBlack)
    ) {
        // Header Ribbon
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = CyberDarkSurface,
            border = BorderStroke(1.dp, CyberCardBorder)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Visibility,
                            contentDescription = null,
                            tint = NeonCyan,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "LIVE SIGHT • VISION AI",
                            color = NeonCyan,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 0.5.sp
                        )
                    }

                    // Live Stream Cockpit Launcher Button
                    Surface(
                        onClick = { showLiveDuplexHud = true },
                        shape = RoundedCornerShape(12.dp),
                        color = NeonEmerald.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, NeonEmerald)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = "Live Duplex",
                                tint = NeonEmerald,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "LIVE DUPLEX",
                                color = NeonEmerald,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Point camera at any document or object for full text OCR extraction, component specs, receipt breakdown & insights.",
                    color = CyberTextSecondary,
                    fontSize = 11.5.sp
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 28.dp)
        ) {
            // Specialized Vision Mode Selection Chips
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "SELECT VISION MODE",
                        color = NeonCyan,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val modes = listOf(
                            Triple("SPATIAL_AR", "👁️ Spatial AR Overlay", NeonCyan),
                            Triple("TRANSLATE_OCR", "🌐 Live Doc Translator", NeonEmerald),
                            Triple("DOCUMENT", "📄 Full Document OCR", NeonPurple),
                            Triple("OBJECT", "📦 Object & Specs", NeonAmber),
                            Triple("RECEIPT", "🧾 Receipt & Bills", NeonCoral),
                            Triple("TECH_CODE", "🧬 Tech & Code Scan", NeonPurple),
                            Triple("CUSTOM", "✏️ Custom Prompt", CyberTextPrimary)
                        )

                        items(modes) { (modeKey, modeTitle, accentColor) ->
                            val isSelected = selectedVisionMode.equals(modeKey, ignoreCase = true)
                            Surface(
                                modifier = Modifier
                                    .testTag("vision_mode_$modeKey")
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { viewModel.setSelectedVisionMode(modeKey) },
                                color = if (isSelected) accentColor.copy(alpha = 0.2f) else CyberDarkSurface,
                                border = BorderStroke(1.dp, if (isSelected) accentColor else CyberCardBorder)
                            ) {
                                Text(
                                    text = modeTitle,
                                    color = if (isSelected) accentColor else CyberTextSecondary,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Capture & Action Controls
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { cameraLauncher.launch(null) },
                        modifier = Modifier
                            .testTag("snap_photo_button")
                            .weight(1.2f)
                            .height(44.dp),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NeonCyan)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PhotoCamera,
                            contentDescription = null,
                            tint = CyberBlack,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("SNAP CAMERA", color = CyberBlack, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = { galleryLauncher.launch("image/*") },
                        modifier = Modifier
                            .testTag("pick_gallery_image_button")
                            .weight(1f)
                            .height(44.dp),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, NeonEmerald)
                    ) {
                        Icon(
                            imageVector = Icons.Default.FolderOpen,
                            contentDescription = null,
                            tint = NeonEmerald,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("GALLERY", color = NeonEmerald, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = {
                            val sample = createSampleTestBitmap()
                            viewModel.analyzeImageWithGemini(sample, selectedVisionMode, customPromptInput)
                        },
                        modifier = Modifier
                            .testTag("test_sample_image_button")
                            .height(44.dp),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, CyberCardBorder)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Image,
                            contentDescription = null,
                            tint = CyberTextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // Image Preview Canvas & AR Bounding Box Layer
            item {
                CyberCard(borderColor = if (selectedBitmap != null) NeonCyan.copy(alpha = 0.6f) else CyberCardBorder) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (selectedBitmap != null) {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                Image(
                                    bitmap = selectedBitmap!!.asImageBitmap(),
                                    contentDescription = "Captured Visual Frame",
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(220.dp)
                                        .clip(RoundedCornerShape(10.dp)),
                                    contentScale = ContentScale.Crop
                                )

                                // Spatial AR Bounding Overlay
                                if (selectedVisionMode.equals("SPATIAL_AR", ignoreCase = true) || selectedVisionMode.equals("DOCUMENT", ignoreCase = true)) {
                                    spatialArBoxes.forEach { box ->
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(box.rectRight - box.rectLeft)
                                                .height((220 * (box.rectBottom - box.rectTop)).dp)
                                                .padding(start = (320 * box.rectLeft).dp, top = (220 * box.rectTop).dp)
                                                .border(
                                                    1.5.dp,
                                                    if (box.category == "OBJECT") NeonCyan else if (box.category == "TEXT") NeonEmerald else NeonAmber,
                                                    RoundedCornerShape(4.dp)
                                                )
                                                .background((if (box.category == "OBJECT") NeonCyan else NeonEmerald).copy(alpha = 0.12f))
                                        ) {
                                            Surface(
                                                modifier = Modifier
                                                    .align(Alignment.TopStart)
                                                    .padding(2.dp),
                                                color = CyberBlack.copy(alpha = 0.85f),
                                                shape = RoundedCornerShape(3.dp)
                                            ) {
                                                Text(
                                                    text = "${box.label} • ${box.distanceMeters}m [${box.confidencePercent}%]",
                                                    color = if (box.category == "OBJECT") NeonCyan else NeonEmerald,
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    fontFamily = FontFamily.Monospace,
                                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                Surface(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(8.dp),
                                    shape = RoundedCornerShape(6.dp),
                                    color = CyberBlack.copy(alpha = 0.85f)
                                ) {
                                    Text(
                                        text = "${selectedBitmap!!.width}x${selectedBitmap!!.height} • ${selectedVisionMode.uppercase()}",
                                        color = NeonCyan,
                                        fontSize = 10.sp,
                                        fontFamily = FontFamily.Monospace,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(140.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(CyberDarkSurface),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        imageVector = Icons.Default.PhotoCamera,
                                        contentDescription = null,
                                        tint = CyberTextMuted,
                                        modifier = Modifier.size(34.dp)
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "Snap photo or pick image from gallery to inspect",
                                        color = CyberTextMuted,
                                        fontSize = 11.5.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Live Document & Text Translator Language Selector
            if (selectedVisionMode.equals("TRANSLATE_OCR", ignoreCase = true)) {
                item {
                    CyberCard(borderColor = NeonEmerald) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "TARGET TRANSLATION LANGUAGE:",
                                    color = NeonEmerald,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                                NeonBadge("REAL-TIME OCR", color = NeonEmerald)
                            }

                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                val languages = listOf("Hindi", "Spanish", "French", "German", "Japanese", "Mandarin")
                                items(languages) { lang ->
                                    val isSel = lang == targetOcrLanguage
                                    Surface(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { viewModel.setTargetOcrLanguage(lang) },
                                        color = if (isSel) NeonEmerald.copy(alpha = 0.25f) else CyberDarkSurface,
                                        border = BorderStroke(1.dp, if (isSel) NeonEmerald else CyberCardBorder)
                                    ) {
                                        Text(
                                            text = lang,
                                            color = if (isSel) NeonEmerald else CyberTextSecondary,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }

                            Button(
                                onClick = { viewModel.runLiveOcrTranslation(targetOcrLanguage) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(42.dp),
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald)
                            ) {
                                Icon(imageVector = Icons.Default.QrCodeScanner, contentDescription = null, tint = CyberBlack, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("TRANSLATE DOCUMENT TO ${targetOcrLanguage.uppercase()}", color = CyberBlack, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // OCR Translation Result Card
            if (ocrTranslationResult != null && selectedVisionMode.equals("TRANSLATE_OCR", ignoreCase = true)) {
                item {
                    val result = ocrTranslationResult!!
                    CyberCard(borderColor = NeonEmerald) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                NeonBadge("LIVE TRANSLATION (${result.detectedLanguage} ➔ ${result.targetLanguage})", color = NeonEmerald)
                                IconButton(
                                    onClick = { viewModel.voiceManager.speak(result.translatedText, "hi") },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(imageVector = Icons.Default.VolumeUp, contentDescription = "Read Translated Text", tint = NeonEmerald, modifier = Modifier.size(18.dp))
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("ORIGINAL OCR DETECTED TEXT:", color = CyberTextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(6.dp),
                                    color = CyberDarkSurface,
                                    border = BorderStroke(1.dp, CyberCardBorder)
                                ) {
                                    Text(result.detectedText, color = CyberTextSecondary, fontSize = 11.sp, modifier = Modifier.padding(8.dp))
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("TRANSLATED OUTPUT (${result.targetLanguage.uppercase()}):", color = NeonEmerald, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(6.dp),
                                    color = CyberDarkSurface,
                                    border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.5f))
                                ) {
                                    Text(result.translatedText, color = NeonEmerald, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(8.dp))
                                }
                            }
                        }
                    }
                }
            }

            // Custom Vision Question Prompt Field
            item {
                OutlinedTextField(
                    value = customPromptInput,
                    onValueChange = { customPromptInput = it },
                    label = { Text("Specific Question / Custom Instruction", color = NeonCyan, fontSize = 11.sp) },
                    placeholder = { Text("e.g. Translate text to Hindi, extract invoice totals, or summarize key clauses...", color = CyberTextMuted, fontSize = 11.sp) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NeonCyan,
                        unfocusedBorderColor = CyberCardBorder,
                        focusedContainerColor = CyberCardSurface,
                        unfocusedContainerColor = CyberCardSurface,
                        focusedTextColor = CyberTextPrimary,
                        unfocusedTextColor = CyberTextPrimary
                    ),
                    maxLines = 2
                )
            }

            // Analysis Result Container
            item {
                if (isAnalyzing) {
                    CyberCard(borderColor = NeonPurple) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(color = NeonPurple, modifier = Modifier.size(24.dp))
                            Column {
                                Text(
                                    text = "INSHAKE VISION AI DEEP SCANNING...",
                                    color = NeonPurple,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                                Text(
                                    text = "Parsing visual geometry, OCR text, and semantic context in ${selectedVisionMode} mode.",
                                    color = CyberTextSecondary,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                } else if (analysisResult != null) {
                    CyberCard(borderColor = NeonEmerald) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                NeonBadge("GEMINI 2025 VISION REPORT", color = NeonEmerald)
                                IconButton(
                                    onClick = { viewModel.voiceManager.speak(analysisResult ?: "", "en") },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.VolumeUp,
                                        contentDescription = "Speak Result",
                                        tint = NeonCyan,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            Text(
                                text = analysisResult ?: "",
                                color = CyberTextPrimary,
                                fontSize = 13.sp,
                                lineHeight = 18.5.sp,
                                fontFamily = FontFamily.SansSerif
                            )
                        }
                    }
                }
            }
        }

        // Live Sight Duplex Streaming Cockpit
        GeminiLiveDuplexHudDialog(
            isOpen = showLiveDuplexHud,
            onDismiss = { showLiveDuplexHud = false }
        )
    }
}

fun createSampleTestBitmap(): Bitmap {
    val bitmap = Bitmap.createBitmap(400, 300, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.drawColor(AndroidColor.parseColor("#081220"))

    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#00F0FF")
        textSize = 22f
        isFakeBoldText = true
    }
    canvas.drawText("SOVEREIGN DATA DOCUMENT #2025", 24f, 50f, paint)

    paint.apply {
        color = AndroidColor.parseColor("#00FF9D")
        textSize = 16f
        isFakeBoldText = false
    }
    canvas.drawText("Owner: Abhishek Saini (Master ID)", 24f, 95f, paint)
    canvas.drawText("Status: World Bank & IMF Verified", 24f, 130f, paint)
    canvas.drawText("1 USD = 95.00 INR (2025 Exchange Rate)", 24f, 165f, paint)
    canvas.drawText("Optical OCR Accuracy: 100% Certified", 24f, 200f, paint)

    paint.color = AndroidColor.parseColor("#9D4EDD")
    canvas.drawRect(24f, 225f, 376f, 265f, paint)

    paint.apply {
        color = AndroidColor.WHITE
        textSize = 15f
        isFakeBoldText = true
    }
    canvas.drawText("SECURE OPTICAL TOKEN #INSHAKE-2025-X", 36f, 250f, paint)

    return bitmap
}
