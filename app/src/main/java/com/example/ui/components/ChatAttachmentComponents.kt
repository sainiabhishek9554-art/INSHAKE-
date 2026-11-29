package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.model.AttachedMediaFile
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

@Composable
fun AttachmentPreviewBanner(
    attachment: AttachedMediaFile,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isError = !attachment.isValid || attachment.validationError != null
    val borderColor = if (isError) NeonCoral else NeonCyan

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 4.dp),
        shape = RoundedCornerShape(12.dp),
        color = CyberDarkSurface,
        border = BorderStroke(
            1.dp,
            if (isError) Brush.horizontalGradient(listOf(NeonCoral, NeonAmber))
            else Brush.horizontalGradient(listOf(NeonCyan, NeonPurple))
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Thumbnail or Type Icon
                if (isError) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(NeonCoral.copy(alpha = 0.2f))
                            .border(1.dp, NeonCoral, RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Validation Error",
                            tint = NeonCoral,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                } else if (attachment.thumbnailBitmap != null) {
                    Image(
                        bitmap = attachment.thumbnailBitmap.asImageBitmap(),
                        contentDescription = "Attachment Thumbnail",
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .border(1.dp, NeonCyan, RoundedCornerShape(8.dp)),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    val badgeColor = when {
                        attachment.isDocx -> NeonCyan
                        attachment.isPdf -> NeonCoral
                        attachment.isText -> NeonEmerald
                        else -> NeonAmber
                    }
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(badgeColor.copy(alpha = 0.2f))
                            .border(1.dp, badgeColor, RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = when {
                                attachment.isDocx -> Icons.Default.Description
                                attachment.isPdf -> Icons.Default.PictureAsPdf
                                attachment.isText -> Icons.Default.Description
                                else -> Icons.Default.FileUpload
                            },
                            contentDescription = null,
                            tint = badgeColor,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = attachment.fileName,
                            color = if (isError) NeonCoral else CyberTextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        NeonBadge(
                            text = if (isError) "INVALID" else attachment.typeBadge,
                            color = if (isError) NeonCoral else NeonCyan
                        )
                    }
                    if (isError) {
                        Text(
                            text = attachment.validationError ?: "Unsupported or corrupted document",
                            color = NeonCoral.copy(alpha = 0.9f),
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else {
                        val wordMetric = if (attachment.wordCount > 0) "${attachment.wordCount} words • " else ""
                        Text(
                            text = "${attachment.formattedSize} • ${wordMetric}RAG & Gemini File API Ready",
                            color = NeonCyan.copy(alpha = 0.8f),
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            IconButton(
                onClick = onRemove,
                modifier = Modifier
                    .testTag("chat_remove_attachment_button")
                    .size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Remove attachment",
                    tint = CyberTextMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun CyberUploadSourceDialog(
    onDismiss: () -> Unit,
    onPickGallery: () -> Unit,
    onPickPdf: () -> Unit,
    onPickDocx: () -> Unit,
    onPickTxt: () -> Unit,
    onPickAllFiles: () -> Unit,
    currentVersion: String
) {
    val scrollState = rememberScrollState()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = CyberBlack,
            border = BorderStroke(1.5.dp, Brush.linearGradient(listOf(NeonCyan, NeonPurple))),
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .heightIn(max = 660.dp)
                .padding(vertical = 16.dp)
                .testTag("cyber_upload_source_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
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
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .background(NeonCyan.copy(alpha = 0.2f), CircleShape)
                                .border(1.dp, NeonCyan, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Collections,
                                contentDescription = null,
                                tint = NeonCyan,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "UPLOAD & INGEST DATA",
                                color = NeonCyan,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                text = "Gemini File API + RAG Vector Ingestion",
                                color = CyberTextSecondary,
                                fontSize = 11.sp
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .testTag("upload_dialog_close_button")
                            .size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = CyberTextMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // AI Version Banner
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = CyberDarkSurface,
                    border = BorderStroke(1.dp, NeonPurple.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Psychology,
                            contentDescription = null,
                            tint = NeonPurple,
                            modifier = Modifier.size(18.dp)
                        )
                        Column {
                            Text(
                                text = "CURRENT AI KNOWLEDGE VERSION",
                                color = NeonPurple,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                text = currentVersion,
                                color = CyberTextPrimary,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }

                Text(
                    text = "Choose an option to upload, validate & analyze:",
                    color = CyberTextSecondary,
                    fontSize = 11.sp
                )

                // Option 1: Gallery / Photos
                UploadOptionCard(
                    title = "Device Gallery / Photos",
                    subtitle = "Scan JPG, PNG, diagrams, receipts, schematics",
                    badgeText = "IMAGE SCAN",
                    badgeColor = NeonAmber,
                    icon = Icons.Default.Collections,
                    iconTint = NeonAmber,
                    testTag = "upload_option_gallery",
                    onClick = {
                        onDismiss()
                        onPickGallery()
                    }
                )

                // Option 2: PDF Document (.pdf)
                UploadOptionCard(
                    title = "PDF Documents & Books",
                    subtitle = "Deep-dive papers, manuals, reports, invoices",
                    badgeText = "PDF INGEST",
                    badgeColor = NeonCoral,
                    icon = Icons.Default.PictureAsPdf,
                    iconTint = NeonCoral,
                    testTag = "upload_option_pdf",
                    onClick = {
                        onDismiss()
                        onPickPdf()
                    }
                )

                // Option 3: Microsoft Word (.docx)
                UploadOptionCard(
                    title = "Word Documents (.docx)",
                    subtitle = "Contracts, resumes, briefs, research notes",
                    badgeText = "DOCX PARSER",
                    badgeColor = NeonCyan,
                    icon = Icons.Default.Description,
                    iconTint = NeonCyan,
                    testTag = "upload_option_docx",
                    onClick = {
                        onDismiss()
                        onPickDocx()
                    }
                )

                // Option 4: Text / Markdown / Code (.txt, .md, .py)
                UploadOptionCard(
                    title = "Text, Markdown & Code",
                    subtitle = "Raw logs, transcripts, prompts, CSV, JSON, Python",
                    badgeText = "TEXT RAG",
                    badgeColor = NeonEmerald,
                    icon = Icons.Default.Description,
                    iconTint = NeonEmerald,
                    testTag = "upload_option_txt",
                    onClick = {
                        onDismiss()
                        onPickTxt()
                    }
                )

                // Option 5: All Files / Any Document
                UploadOptionCard(
                    title = "All Files & Documents",
                    subtitle = "Select any file format from device storage",
                    badgeText = "ANY FILE",
                    badgeColor = NeonPurple,
                    icon = Icons.Default.FileUpload,
                    iconTint = NeonPurple,
                    testTag = "upload_option_all_files",
                    onClick = {
                        onDismiss()
                        onPickAllFiles()
                    }
                )

                // Footer note
                Text(
                    text = "💡 Uploaded documents are parsed, indexed via RAG & Gemini File API, update the AI version, and you can query any topic inside them at any time.",
                    color = CyberTextMuted,
                    fontSize = 9.5.sp,
                    lineHeight = 13.sp
                )
            }
        }
    }
}

@Composable
private fun UploadOptionCard(
    title: String,
    subtitle: String,
    badgeText: String,
    badgeColor: androidx.compose.ui.graphics.Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: androidx.compose.ui.graphics.Color,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .testTag(testTag),
        color = CyberCardSurface,
        border = BorderStroke(1.dp, CyberCardBorder)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(iconTint.copy(alpha = 0.15f))
                    .border(1.dp, iconTint.copy(alpha = 0.5f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(22.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = title,
                        color = CyberTextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    NeonBadge(badgeText, color = badgeColor)
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = CyberTextSecondary,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
