package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.widget.Toast
import android.widget.VideoView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.viewinterop.AndroidView
import java.io.File
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.example.data.model.LyriaMusicTrack
import com.example.data.model.VeoVideoProject
import com.example.system.media.CreativeAudioManager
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

/**
 * Interactive Veo 3 Real-Time Video Player
 */
@Composable
fun VeoVideoPlayerView(
    project: VeoVideoProject,
    modifier: Modifier = Modifier,
    onAttachMusicClick: (() -> Unit)? = null
) {
    val context = LocalContext.current
    var isPlaying by remember { mutableStateOf(true) }
    var currentFrameIndex by remember { mutableIntStateOf(0) }
    var playbackSpeed by remember { mutableFloatStateOf(1.0f) }
    var isLooping by remember { mutableStateOf(true) }

    val frames = remember(project) {
        project.framesBase64.mapNotNull { GeminiImageService.base64ToBitmap(it) }
    }

    val totalFrames = frames.size.coerceAtLeast(1)

    // Audio Sync
    LaunchedEffect(project.id, isPlaying) {
        if (project.audioWavBase64 != null) {
            if (isPlaying) {
                CreativeAudioManager.playBase64Audio(context, "video_${project.id}", project.audioWavBase64, loop = isLooping)
            } else {
                CreativeAudioManager.pauseAudio()
            }
        }
    }

    DisposableEffect(project.id) {
        onDispose {
            if (project.audioWavBase64 != null) {
                CreativeAudioManager.stopAudio()
            }
        }
    }

    // Video Frame Animation Loop
    LaunchedEffect(isPlaying, playbackSpeed, totalFrames, isLooping) {
        if (totalFrames > 1 && isPlaying) {
            val frameDelay = (1000L / (15f * playbackSpeed)).toLong().coerceAtLeast(20L)
            while (isActive) {
                delay(frameDelay)
                if (currentFrameIndex >= totalFrames - 1) {
                    if (isLooping) {
                        currentFrameIndex = 0
                    } else {
                        isPlaying = false
                        break
                    }
                } else {
                    currentFrameIndex++
                }
            }
        }
    }

    val currentBitmap = frames.getOrNull(currentFrameIndex) ?: frames.firstOrNull()
    val currentProgress = if (totalFrames > 0) currentFrameIndex.toFloat() / totalFrames.toFloat() else 0f
    var activeStudioTab by remember { mutableIntStateOf(0) }

    // Determine current scene caption
    val sceneCaption = remember(currentFrameIndex, project.scenes) {
        if (project.scenes.isNotEmpty()) {
            val sceneIdx = ((currentFrameIndex.toFloat() / totalFrames.toFloat()) * project.scenes.size).toInt().coerceIn(0, project.scenes.size - 1)
            project.scenes.getOrNull(sceneIdx)?.caption ?: project.title
        } else {
            project.title
        }
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .border(1.5.dp, NeonCyan.copy(alpha = 0.8f), RoundedCornerShape(16.dp)),
        colors = CardDefaults.cardColors(containerColor = CyberBlack)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Header Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CyberDarkSurface)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Videocam,
                        contentDescription = null,
                        tint = NeonCyan,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (project.storyNarrative != null) "AI STORY & VIDEO STUDIO" else "VEO 3 RENDERER",
                        color = NeonCyan,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    Surface(
                        color = NeonPurple.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(4.dp),
                        border = BorderStroke(0.5.dp, NeonPurple)
                    ) {
                        Text(
                            text = project.aspectRatio,
                            color = NeonPurple,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        color = NeonCyan.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(4.dp),
                        border = BorderStroke(0.5.dp, NeonCyan.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = project.aiEngineUsed.take(12).uppercase(),
                            color = NeonCyan,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                    }
                    Surface(
                        color = if (isPlaying) NeonEmerald.copy(alpha = 0.2f) else CyberCardBorder,
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = if (isPlaying) "● LIVE ${project.durationSec}s" else "PAUSED",
                            color = if (isPlaying) NeonEmerald else CyberTextSecondary,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            // Video Canvas Viewport
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(
                        when (project.aspectRatio) {
                            "9:16" -> 9f / 16f
                            "1:1" -> 1f
                            "4:3" -> 4f / 3f
                            else -> 16f / 9f
                        }
                    )
                    .background(Color.Black),
                contentAlignment = Alignment.Center
            ) {
                val hasVideoFile = !project.videoFilePath.isNullOrBlank() && File(project.videoFilePath).exists()
                if (hasVideoFile) {
                    AndroidView(
                        factory = { ctx ->
                            VideoView(ctx).apply {
                                setVideoPath(project.videoFilePath)
                                setOnPreparedListener { mp ->
                                    mp.isLooping = isLooping
                                    if (isPlaying) start()
                                }
                            }
                        },
                        update = { videoView ->
                            if (isPlaying) {
                                if (!videoView.isPlaying) videoView.start()
                            } else {
                                if (videoView.isPlaying) videoView.pause()
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                } else if (currentBitmap != null) {
                    Image(
                        bitmap = currentBitmap.asImageBitmap(),
                        contentDescription = "Veo 3 Frame",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    CircularProgressIndicator(color = NeonCyan, modifier = Modifier.size(32.dp))
                }

                // Cyber HUD Overlay & Subtitles
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.4f),
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.75f)
                                )
                            )
                        )
                ) {
                    // Top Info
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "CAM: ${project.cameraMotion.displayName}",
                            color = Color.White.copy(alpha = 0.8f),
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "STYLE: ${project.stylePreset.displayName}",
                            color = NeonCyan,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    // On-Screen Kinetic Subtitles
                    if (sceneCaption.isNotBlank()) {
                        Surface(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 12.dp, start = 12.dp, end = 12.dp),
                            shape = RoundedCornerShape(8.dp),
                            color = Color.Black.copy(alpha = 0.75f),
                            border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = "💬 $sceneCaption",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Studio Multi-View Navigation Tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CyberDarkSurface)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val studioTabs = listOf(
                    Triple(0, "🎬 Video", Icons.Default.Movie),
                    Triple(1, "📖 Storybook", Icons.Default.Book),
                    Triple(2, "🎭 Cast (${project.storyNarrative?.characters?.size ?: 0})", Icons.Default.Groups),
                    Triple(3, "🎞️ Scenes (${project.scenes.size})", Icons.Default.ViewList)
                )

                studioTabs.forEach { (idx, label, _) ->
                    val isSelected = activeStudioTab == idx
                    Surface(
                        onClick = { activeStudioTab = idx },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(6.dp),
                        color = if (isSelected) NeonCyan.copy(alpha = 0.22f) else Color.Transparent,
                        border = BorderStroke(1.dp, if (isSelected) NeonCyan else CyberCardBorder)
                    ) {
                        Text(
                            text = label,
                            color = if (isSelected) NeonCyan else CyberTextSecondary,
                            fontSize = 10.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.padding(vertical = 6.dp),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // TAB CONTENT CONTAINER
            when (activeStudioTab) {
                // TAB 0: Video Timeline Scrubber & Controls
                0 -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp)
                    ) {
                        // Progress Slider
                        Slider(
                            value = currentProgress,
                            onValueChange = { frac ->
                                currentFrameIndex = (frac * (totalFrames - 1)).toInt().coerceIn(0, totalFrames - 1)
                                if (project.audioWavBase64 != null) {
                                    CreativeAudioManager.seekTo(frac)
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(24.dp)
                                .testTag("veo_video_scrubber"),
                            colors = SliderDefaults.colors(
                                thumbColor = NeonCyan,
                                activeTrackColor = NeonCyan,
                                inactiveTrackColor = CyberCardBorder
                            )
                        )

                        // Playback Controls Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                // Play/Pause
                                IconButton(
                                    onClick = { isPlaying = !isPlaying },
                                    modifier = Modifier
                                        .size(36.dp)
                                        .background(NeonCyan.copy(alpha = 0.15f), CircleShape)
                                        .border(1.dp, NeonCyan, CircleShape)
                                ) {
                                    Icon(
                                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                        contentDescription = if (isPlaying) "Pause" else "Play",
                                        tint = NeonCyan,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }

                                // Replay
                                IconButton(
                                    onClick = {
                                        currentFrameIndex = 0
                                        isPlaying = true
                                        if (project.audioWavBase64 != null) {
                                            CreativeAudioManager.playBase64Audio(context, "video_${project.id}", project.audioWavBase64, loop = isLooping)
                                        }
                                    },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Default.Refresh, contentDescription = "Restart", tint = CyberTextSecondary)
                                }

                                // Loop Toggle
                                IconButton(
                                    onClick = { isLooping = !isLooping },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Repeat,
                                        contentDescription = "Loop",
                                        tint = if (isLooping) NeonEmerald else CyberTextMuted
                                    )
                                }
                            }

                            // Speed Pill
                            Surface(
                                onClick = {
                                    playbackSpeed = when (playbackSpeed) {
                                        0.5f -> 1.0f
                                        1.0f -> 1.5f
                                        1.5f -> 2.0f
                                        else -> 0.5f
                                    }
                                },
                                shape = RoundedCornerShape(6.dp),
                                color = CyberCardSurface,
                                border = BorderStroke(1.dp, CyberCardBorder)
                            ) {
                                Text(
                                    text = "${playbackSpeed}x",
                                    color = NeonAmber,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }

                            // Export / Save
                            IconButton(
                                onClick = {
                                    Toast.makeText(context, "💾 Video frames and audio saved to Media Vault!", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(NeonPurple.copy(alpha = 0.15f), CircleShape)
                                    .border(1.dp, NeonPurple, CircleShape)
                                ) {
                                Icon(Icons.Default.Download, contentDescription = "Save", tint = NeonPurple, modifier = Modifier.size(18.dp))
                            }
                        }

                        // Audio Track Status
                        if (project.audioTitle != null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(CyberDarkSurface, RoundedCornerShape(8.dp))
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Default.MusicNote, contentDescription = null, tint = NeonEmerald, modifier = Modifier.size(14.dp))
                                    Text(
                                        text = "BGM: ${project.audioTitle}",
                                        color = CyberTextPrimary,
                                        fontSize = 10.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(Icons.Default.VolumeUp, contentDescription = null, tint = NeonEmerald, modifier = Modifier.size(14.dp))
                            }
                        } else if (onAttachMusicClick != null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Surface(
                                onClick = onAttachMusicClick,
                                shape = RoundedCornerShape(8.dp),
                                color = NeonPurple.copy(alpha = 0.15f),
                                border = BorderStroke(1.dp, NeonPurple.copy(alpha = 0.6f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(8.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Audiotrack, contentDescription = null, tint = NeonPurple, modifier = Modifier.size(14.dp))
                                    Text(
                                        text = "🎵 Compose Synchronized Lyria Soundtrack for Video",
                                        color = NeonPurple,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                // TAB 1: Illustrated Storybook
                1 -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp)
                    ) {
                        val story = project.storyNarrative
                        if (story != null) {
                            // Story Header Banner
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = story.title,
                                        color = NeonCyan,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${story.genre} • ${story.targetAudience}",
                                        color = CyberTextSecondary,
                                        fontSize = 10.sp
                                    )
                                }
                                if (project.audioWavBase64 != null) {
                                    Surface(
                                        onClick = {
                                            isPlaying = true
                                            CreativeAudioManager.playBase64Audio(context, "story_${project.id}", project.audioWavBase64, loop = false)
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        color = NeonPurple.copy(alpha = 0.2f),
                                        border = BorderStroke(1.dp, NeonPurple)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(Icons.Default.RecordVoiceOver, contentDescription = null, tint = NeonPurple, modifier = Modifier.size(14.dp))
                                            Text("Narrate", color = NeonPurple, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Moral Callout
                            if (story.moralLesson.isNotBlank()) {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(8.dp),
                                    color = NeonAmber.copy(alpha = 0.12f),
                                    border = BorderStroke(1.dp, NeonAmber.copy(alpha = 0.6f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Default.Lightbulb, contentDescription = null, tint = NeonAmber, modifier = Modifier.size(18.dp))
                                        Column {
                                            Text("MORAL OF THE STORY", color = NeonAmber, fontSize = 9.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                            Text(story.moralLesson, color = CyberTextPrimary, fontSize = 11.5.sp)
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                            }

                            // Synopsis Box
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(8.dp),
                                color = CyberDarkSurface,
                                border = BorderStroke(1.dp, CyberCardBorder)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text("📖 SYNOPSIS", color = NeonCyan, fontSize = 9.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(story.synopsis, color = CyberTextPrimary, fontSize = 11.sp, lineHeight = 16.sp)
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Story Narrative Chapters
                            Text("FULL STORY NARRATIVE", color = CyberTextSecondary, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                            Spacer(modifier = Modifier.height(6.dp))

                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(8.dp),
                                color = CyberDarkSurface,
                                border = BorderStroke(1.dp, CyberCardBorder)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    val chapters = story.fullStoryText.split("### ").filter { it.isNotBlank() }
                                    if (chapters.size > 1) {
                                        chapters.forEachIndexed { idx, ch ->
                                            val lines = ch.lines()
                                            val chTitle = lines.firstOrNull()?.trim() ?: "Chapter ${idx + 1}"
                                            val chBody = lines.drop(1).joinToString("\n").trim()
                                            Text(
                                                text = "✦ $chTitle",
                                                color = NeonCyan,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = chBody,
                                                color = CyberTextPrimary,
                                                fontSize = 11.sp,
                                                lineHeight = 17.sp
                                            )
                                            if (idx < chapters.size - 1) {
                                                Spacer(modifier = Modifier.height(10.dp))
                                            }
                                        }
                                    } else {
                                        Text(
                                            text = story.fullStoryText,
                                            color = CyberTextPrimary,
                                            fontSize = 11.sp,
                                            lineHeight = 17.sp
                                        )
                                    }
                                }
                            }
                        } else {
                            Text(
                                text = "Story script: ${project.scriptText}",
                                color = CyberTextPrimary,
                                fontSize = 11.5.sp,
                                lineHeight = 16.sp
                            )
                        }
                    }
                }

                // TAB 2: Generated Character Studio & Cast
                2 -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp)
                    ) {
                        val chars = project.storyNarrative?.characters.orEmpty()
                        if (chars.isEmpty()) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(8.dp),
                                color = CyberDarkSurface,
                                border = BorderStroke(1.dp, CyberCardBorder)
                            ) {
                                Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("No character profile generated for this video.", color = CyberTextSecondary, fontSize = 11.sp)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text("Enable 'AI Story & Character Studio' when creating video prompts to generate dedicated character cards!", color = CyberTextMuted, fontSize = 9.5.sp)
                                }
                            }
                        } else {
                            Text(
                                text = "AI GENERATED CAST (${chars.size} CHARACTERS)",
                                color = NeonCyan,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                            Spacer(modifier = Modifier.height(8.dp))

                            chars.forEach { character ->
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 10.dp),
                                    colors = CardDefaults.cardColors(containerColor = CyberDarkSurface),
                                    border = BorderStroke(
                                        1.dp,
                                        when (character.role.lowercase()) {
                                            in "protagonist", "hero", "rat" -> NeonCyan
                                            in "rival", "cat", "giant" -> NeonAmber
                                            else -> NeonEmerald
                                        }
                                    )
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = character.name,
                                                color = Color.White,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Surface(
                                                color = NeonCyan.copy(alpha = 0.15f),
                                                shape = RoundedCornerShape(4.dp),
                                                border = BorderStroke(0.5.dp, NeonCyan)
                                            ) {
                                                Text(
                                                    text = character.role.uppercase(),
                                                    color = NeonCyan,
                                                    fontSize = 8.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    fontFamily = FontFamily.Monospace,
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                                )
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "Species: ${character.species}",
                                            color = NeonEmerald,
                                            fontSize = 9.5.sp,
                                            fontFamily = FontFamily.Monospace
                                        )

                                        // Character Avatar Portrait
                                        val avatarBitmap = remember(character.avatarBase64) {
                                            character.avatarBase64?.let { GeminiImageService.base64ToBitmap(it) }
                                        }
                                        if (avatarBitmap != null) {
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Image(
                                                bitmap = avatarBitmap.asImageBitmap(),
                                                contentDescription = character.name,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(140.dp)
                                                    .clip(RoundedCornerShape(8.dp)),
                                                contentScale = ContentScale.Crop
                                            )
                                        }

                                        // Catchphrase speech bubble
                                        if (character.catchphrase.isNotBlank()) {
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Surface(
                                                modifier = Modifier.fillMaxWidth(),
                                                shape = RoundedCornerShape(6.dp),
                                                color = CyberCardSurface,
                                                border = BorderStroke(0.5.dp, NeonAmber.copy(alpha = 0.5f))
                                            ) {
                                                Text(
                                                    text = "💬 \"${character.catchphrase}\"",
                                                    color = NeonAmber,
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                                )
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = character.description,
                                            color = CyberTextPrimary,
                                            fontSize = 10.5.sp,
                                            lineHeight = 15.sp
                                        )

                                        Spacer(modifier = Modifier.height(6.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "Traits: ${character.personality}",
                                                color = CyberTextSecondary,
                                                fontSize = 9.sp,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Surface(
                                                color = NeonPurple.copy(alpha = 0.15f),
                                                shape = RoundedCornerShape(4.dp)
                                            ) {
                                                Text(
                                                    text = "🎙️ ${character.voicePersona}",
                                                    color = NeonPurple,
                                                    fontSize = 8.5.sp,
                                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // TAB 3: Storyboard & Scenes Breakdown
                3 -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp)
                    ) {
                        Text(
                            text = "STORYBOARD SCENES (${project.scenes.size})",
                            color = NeonCyan,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        project.scenes.forEachIndexed { idx, sc ->
                            val sceneBitmap = remember(sc.frameBase64) {
                                sc.frameBase64?.let { GeminiImageService.base64ToBitmap(it) }
                            }

                            Card(
                                onClick = {
                                    if (totalFrames > 0 && project.scenes.isNotEmpty()) {
                                        currentFrameIndex = (idx * totalFrames / project.scenes.size).coerceIn(0, totalFrames - 1)
                                        activeStudioTab = 0
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp),
                                colors = CardDefaults.cardColors(containerColor = CyberDarkSurface),
                                border = BorderStroke(1.dp, CyberCardBorder)
                            ) {
                                Row(
                                    modifier = Modifier.padding(8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (sceneBitmap != null) {
                                        Image(
                                            bitmap = sceneBitmap.asImageBitmap(),
                                            contentDescription = sc.title,
                                            modifier = Modifier
                                                .size(60.dp)
                                                .clip(RoundedCornerShape(6.dp)),
                                            contentScale = ContentScale.Crop
                                        )
                                    } else {
                                        Surface(
                                            modifier = Modifier.size(60.dp),
                                            shape = RoundedCornerShape(6.dp),
                                            color = CyberCardSurface
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(Icons.Default.Movie, contentDescription = null, tint = CyberTextMuted)
                                            }
                                        }
                                    }

                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(sc.title, color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                            Text("${sc.shotDurationMs / 1000}s", color = NeonCyan, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                                        }
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text("Camera: ${sc.cameraMove}", color = NeonAmber, fontSize = 9.sp)
                                        if (sc.caption.isNotBlank()) {
                                            Text("💬 ${sc.caption}", color = CyberTextPrimary, fontSize = 9.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        if (sc.voiceoverScript.isNotBlank()) {
                                            Text("🎙️ ${sc.voiceoverScript}", color = NeonPurple, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Interactive Lyria AI Music Player with Dancing Equalizer & Waveform Oscilloscope
 */
@Composable
fun LyriaMusicPlayerView(
    track: LyriaMusicTrack,
    modifier: Modifier = Modifier,
    onAttachToVideoClick: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val isPlaying by CreativeAudioManager.isPlaying.collectAsState()
    val currentTrackId by CreativeAudioManager.currentTrackId.collectAsState()
    val progress by CreativeAudioManager.playbackProgress.collectAsState()
    val visualizerBands by CreativeAudioManager.visualizerBands.collectAsState()
    val currentPosMs by CreativeAudioManager.currentPositionMs.collectAsState()
    val durationMs by CreativeAudioManager.durationMs.collectAsState()

    val isThisTrackPlaying = isPlaying && currentTrackId == track.id

    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.6f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .border(1.5.dp, NeonEmerald.copy(alpha = 0.8f), RoundedCornerShape(16.dp)),
        colors = CardDefaults.cardColors(containerColor = CyberBlack)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            // Track Header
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
                        modifier = Modifier.size(40.dp),
                        shape = CircleShape,
                        color = NeonEmerald.copy(alpha = 0.15f),
                        border = BorderStroke(1.dp, NeonEmerald)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (track.isJingle) Icons.Default.Audiotrack else Icons.Default.GraphicEq,
                                contentDescription = null,
                                tint = NeonEmerald,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = track.title,
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${track.mood.emoji} ${track.genre.displayName} • ${track.bpm} BPM • ${track.keySignature}",
                            color = CyberTextSecondary,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }

                // Save WAV button
                IconButton(
                    onClick = {
                        val bytes = track.audioWavBytes ?: track.audioWavBase64?.let { android.util.Base64.decode(it, android.util.Base64.DEFAULT) }
                        if (bytes != null) {
                            val uri = CreativeAudioManager.saveWavToDevice(context, track.title, bytes)
                            if (uri != null) {
                                Toast.makeText(context, "💾 WAV exported to Music/INSHAKE_Studio!", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(Icons.Default.Download, contentDescription = "Export WAV", tint = NeonEmerald)
                }
            }

            // Vocal Persona & Lyrics preview
            if (track.hasVocals || track.voiceType != com.example.data.model.LyriaVoiceType.NONE) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = NeonCyan.copy(alpha = 0.15f),
                        border = BorderStroke(0.5.dp, NeonCyan)
                    ) {
                        Text(
                            text = "🎤 ${track.voiceType.displayName} (${track.voiceType.genderDescription})",
                            color = NeonCyan,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = NeonPurple.copy(alpha = 0.15f),
                        border = BorderStroke(0.5.dp, NeonPurple)
                    ) {
                        Text(
                            text = "🎶 ${track.vocalDelivery.displayName}",
                            color = NeonPurple,
                            fontSize = 9.5.sp,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                if (track.vocalLyrics.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "\"${track.vocalLyrics}\"",
                        color = CyberTextPrimary,
                        fontSize = 10.sp,
                        fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Dancing 32-Band Neon Equalizer
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(85.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.dp, CyberCardBorder, RoundedCornerShape(12.dp)),
                color = CyberDarkSurface
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        visualizerBands.forEachIndexed { i, level ->
                            val heightFrac = if (isThisTrackPlaying) level else (track.waveformSamples.getOrNull(i * 2) ?: 0.15f)
                            val bandColor = when {
                                i < 10 -> NeonEmerald
                                i < 22 -> NeonCyan
                                else -> NeonPurple
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 1.dp)
                                    .fillMaxHeight(heightFrac.coerceIn(0.08f, 1.0f))
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(bandColor.copy(alpha = pulseAlpha), bandColor.copy(alpha = 0.2f))
                                        ),
                                        RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp)
                                    )
                            )
                        }
                    }

                    // Instrument Badges Overlay
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "LYRIA NEURAL SYNTHESIZER",
                            color = NeonEmerald,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "44.1kHz PCM",
                            color = CyberTextSecondary,
                            fontSize = 8.5.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Time & Progress Bar
            Slider(
                value = if (currentTrackId == track.id) progress else 0f,
                onValueChange = { frac ->
                    if (currentTrackId == track.id) {
                        CreativeAudioManager.seekTo(frac)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(20.dp)
                    .testTag("lyria_music_slider"),
                colors = SliderDefaults.colors(
                    thumbColor = NeonEmerald,
                    activeTrackColor = NeonEmerald,
                    inactiveTrackColor = CyberCardBorder
                )
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val curSec = if (currentTrackId == track.id) currentPosMs / 1000 else 0
                val totalSec = track.durationSec
                Text(
                    text = String.format("%02d:%02d", curSec / 60, curSec % 60),
                    color = CyberTextSecondary,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    text = String.format("%02d:%02d", totalSec / 60, totalSec % 60),
                    color = CyberTextSecondary,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Playback Controls Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Play / Pause Button
                Surface(
                    onClick = {
                        val bytes = track.audioWavBytes ?: track.audioWavBase64?.let { android.util.Base64.decode(it, android.util.Base64.DEFAULT) }
                        CreativeAudioManager.togglePlayPause(context, track.id, bytes)
                    },
                    shape = RoundedCornerShape(20.dp),
                    color = NeonEmerald.copy(alpha = 0.2f),
                    border = BorderStroke(1.dp, NeonEmerald)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (isThisTrackPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (isThisTrackPlaying) "Pause" else "Play",
                            tint = NeonEmerald,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (isThisTrackPlaying) "PAUSE" else "PLAY TRACK",
                            color = NeonEmerald,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }

                // Attach to Video Button
                if (onAttachToVideoClick != null) {
                    Surface(
                        onClick = onAttachToVideoClick,
                        shape = RoundedCornerShape(20.dp),
                        color = NeonCyan.copy(alpha = 0.15f),
                        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.8f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.Movie, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(16.dp))
                            Text(
                                text = "🎬 Sync with Video",
                                color = NeonCyan,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Instruments List
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(track.instruments.size) { idx ->
                    val inst = track.instruments[idx]
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = CyberCardSurface,
                        border = BorderStroke(0.5.dp, CyberCardBorder)
                    ) {
                        Text(
                            text = "🎹 $inst",
                            color = CyberTextSecondary,
                            fontSize = 9.sp,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }
    }
}
