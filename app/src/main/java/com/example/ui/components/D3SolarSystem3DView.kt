package com.example.ui.components

import android.annotation.SuppressLint
import android.graphics.Color as AndroidColor
import android.view.View
import android.view.ViewGroup
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.system.space.SolarSystem3DDataService
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class Solar3DEngineMode(val title: String, val badge: String) {
    NATIVE_CANVAS("🚀 3D GL Canvas", "60 FPS NATIVE"),
    D3_WEBVIEW("🌐 D3.js 3D Engine", "WEBVIEW ORRERY")
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun D3SolarSystem3DView(
    onHapticFeedback: () -> Unit = {},
    isFullscreen: Boolean = false,
    onToggleFullscreen: (Boolean) -> Unit = {}
) {
    var engineMode by remember { mutableStateOf(Solar3DEngineMode.NATIVE_CANVAS) }
    var simTimestamp by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var timeWarpFactor by remember { mutableDoubleStateOf(1.0) } // 0 = pause, 1 = 1x real-time, 100 = 100x, etc.
    var isPaused by remember { mutableStateOf(false) }
    var selectedBodyId by remember { mutableStateOf("earth") }

    // Cached live bodies state
    var currentBodies by remember {
        mutableStateOf(SolarSystem3DDataService.calculateLive3DSystem(simTimestamp))
    }

    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    // Simulation Clock loop
    LaunchedEffect(isPaused, timeWarpFactor) {
        while (true) {
            delay(1000L)
            if (!isPaused) {
                val stepMillis = (1000L * timeWarpFactor).toLong()
                simTimestamp += stepMillis
                val updatedBodies = SolarSystem3DDataService.calculateLive3DSystem(simTimestamp)
                currentBodies = updatedBodies

                // Push to D3 WebView if active
                val jsonPayload = SolarSystem3DDataService.toJsonPayload(updatedBodies, simTimestamp)
                webViewRef?.post {
                    webViewRef?.evaluateJavascript(
                        "window.updateLiveEphemeris(${JSONObjectStringEscape(jsonPayload)});",
                        null
                    )
                }
            }
        }
    }

    val selectedBody = currentBodies.find { it.id == selectedBodyId } ?: currentBodies.firstOrNull()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF04060A))
    ) {
        // TOP ENGINE SWITCHER BAR
        Surface(
            color = Color(0xFF070B14),
            border = androidx.compose.foundation.BorderStroke(0.6.dp, Color(0xFF1E293B)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Solar3DEngineMode.values().forEach { mode ->
                        val isSel = engineMode == mode
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isSel) Color(0xFF00E5FF).copy(alpha = 0.2f) else Color(0xFF131C2E),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (isSel) Color(0xFF00E5FF) else Color(0xFF1E293B)
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    onHapticFeedback()
                                    engineMode = mode
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = mode.title,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSel) Color(0xFF00E5FF) else Color(0xFFCBD5E1)
                                )
                                Surface(
                                    shape = RoundedCornerShape(3.dp),
                                    color = if (isSel) Color(0xFF00E5FF).copy(alpha = 0.3f) else Color(0xFF1E293B)
                                ) {
                                    Text(
                                        text = mode.badge,
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Black,
                                        fontFamily = FontFamily.Monospace,
                                        color = if (isSel) Color(0xFF00E5FF) else Color(0xFF94A3B8),
                                        modifier = Modifier.padding(horizontal = 3.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Fullscreen / Minimize Toggle Button
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (isFullscreen) Color(0xFFFFB74D).copy(alpha = 0.25f) else Color(0xFF00E5FF).copy(alpha = 0.2f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, if (isFullscreen) Color(0xFFFFB74D) else Color(0xFF00E5FF)),
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable {
                            onHapticFeedback()
                            onToggleFullscreen(!isFullscreen)
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (isFullscreen) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                            contentDescription = if (isFullscreen) "Minimize" else "Fullscreen",
                            tint = if (isFullscreen) Color(0xFFFFB74D) else Color(0xFF00E5FF),
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (isFullscreen) "MINIMIZE" else "FULLSCREEN",
                            color = if (isFullscreen) Color(0xFFFFB74D) else Color(0xFF00E5FF),
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }

        // ENGINE CONTENT
        if (engineMode == Solar3DEngineMode.NATIVE_CANVAS) {
            Native3DSolarSystemCanvas(
                onHapticFeedback = onHapticFeedback,
                isFullscreen = isFullscreen,
                onToggleFullscreen = onToggleFullscreen,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            // D3.JS EMBEDDED WEBVIEW ENGINE
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (!isFullscreen) Modifier.verticalScroll(rememberScrollState()) else Modifier)
            ) {
                // Status Bar for D3
                Surface(
                    color = Color(0xFF090D16),
                    tonalElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "D3 3D EPHEMERIS",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF00E5FF),
                                        letterSpacing = 1.sp
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(Color(0xFF00E5FF).copy(alpha = 0.15f))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = if (isPaused) "PAUSED" else "${timeWarpFactor.toInt()}x WARP",
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF00E5FF)
                                        )
                                    }
                                }
                                Text(
                                    text = SimpleDateFormat("yyyy-MM-dd HH:mm:ss 'UTC'", Locale.US).format(Date(simTimestamp)),
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    color = Color(0xFF94A3B8)
                                )
                            }

                            // Time travel controls
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                IconButton(
                                    onClick = {
                                        onHapticFeedback()
                                        isPaused = !isPaused
                                    },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                                        contentDescription = "Pause or Play",
                                        tint = if (isPaused) Color(0xFF00E5FF) else Color(0xFFFFB74D),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color(0xFF1E293B))
                                        .clickable {
                                            onHapticFeedback()
                                            timeWarpFactor = when (timeWarpFactor) {
                                                1.0 -> 10.0
                                                10.0 -> 100.0
                                                100.0 -> 1000.0
                                                1000.0 -> 10000.0
                                                else -> 1.0
                                            }
                                        }
                                        .padding(horizontal = 8.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = "${timeWarpFactor.toInt()}x",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }

                                IconButton(
                                    onClick = {
                                        onHapticFeedback()
                                        simTimestamp = System.currentTimeMillis()
                                        timeWarpFactor = 1.0
                                        isPaused = false
                                        currentBodies = SolarSystem3DDataService.calculateLive3DSystem(simTimestamp)
                                        val json = SolarSystem3DDataService.toJsonPayload(currentBodies, simTimestamp)
                                        webViewRef?.evaluateJavascript(
                                            "window.updateLiveEphemeris(${JSONObjectStringEscape(json)});",
                                            null
                                        )
                                    },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Refresh,
                                        contentDescription = "Sync Now",
                                        tint = Color(0xFF64748B),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        // Target Chips
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val keyTargets = listOf(
                                "sun" to "☀️ Sun",
                                "earth" to "🌍 Earth",
                                "moon" to "🌕 Moon",
                                "iss" to "🛰️ ISS",
                                "jwst" to "✨ JWST",
                                "mars" to "🔴 Mars",
                                "jupiter" to "♃ Jupiter",
                                "saturn" to "🪐 Saturn"
                            )

                            for ((id, label) in keyTargets) {
                                val isSel = selectedBodyId == id
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (isSel) Color(0xFF00E5FF).copy(alpha = 0.2f) else Color(0xFF131C2E))
                                        .border(
                                            width = 1.dp,
                                            color = if (isSel) Color(0xFF00E5FF) else Color(0xFF1E293B),
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .clickable {
                                            onHapticFeedback()
                                            selectedBodyId = id
                                            webViewRef?.evaluateJavascript(
                                                "if (window.focusOn) { window.focusOn('$id'); }",
                                                null
                                            )
                                        }
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = label,
                                        fontSize = 11.sp,
                                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSel) Color(0xFF00E5FF) else Color(0xFFCBD5E1)
                                    )
                                }
                            }
                        }
                    }
                }

                // D3 Webview Canvas
                Box(
                    modifier = if (isFullscreen) {
                        Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    } else {
                        Modifier
                            .fillMaxWidth()
                            .height(380.dp)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(12.dp))
                    }
                ) {
                    AndroidView(
                        factory = { ctx ->
                            WebView(ctx).apply {
                                layoutParams = ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                                setBackgroundColor(AndroidColor.parseColor("#04060A"))
                                setLayerType(View.LAYER_TYPE_HARDWARE, null)

                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = true
                                settings.allowFileAccess = true
                                settings.loadWithOverviewMode = true
                                settings.useWideViewPort = true
                                settings.setSupportZoom(true)
                                settings.builtInZoomControls = false

                                webChromeClient = android.webkit.WebChromeClient()
                                webViewClient = object : WebViewClient() {}

                                val initialJson = SolarSystem3DDataService.toJsonPayload(currentBodies, simTimestamp)
                                val fullHtml = SolarSystem3DDataService.buildD3Html(initialJson)
                                loadDataWithBaseURL("about:blank", fullHtml, "text/html", "UTF-8", null)

                                webViewRef = this
                            }
                        },
                        update = { webView ->
                            webViewRef = webView
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Selected Object Card for D3
                if (selectedBody != null) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF090E1A)),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF00E5FF).copy(alpha = 0.35f))
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(text = selectedBody.symbol, fontSize = 16.sp)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = selectedBody.name.uppercase(),
                                        color = Color(0xFF00E5FF),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                }
                                Text(
                                    text = "${selectedBody.type}${if (selectedBody.parentId != null) " • Orbiting ${selectedBody.parentId.uppercase()}" else ""}",
                                    color = Color(0xFF94A3B8),
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Earth Dist: ${String.format(Locale.US, "%.3f", selectedBody.distanceEarthAu)} AU",
                                    color = Color(0xFFCBD5E1),
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                                Text(
                                    text = "Speed: ${String.format(Locale.US, "%.1f", selectedBody.orbitalSpeedKmS)} km/s",
                                    color = Color(0xFF4ADE80),
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                                Text(
                                    text = "Sun Dist: ${String.format(Locale.US, "%.3f", selectedBody.distanceSunAu)} AU",
                                    color = Color(0xFFFFB74D),
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }
                }

                if (!isFullscreen) {
                    // Live Ephemeris Summary for D3 Mode
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF090E1A)),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF1E293B))
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "D3 SOLAR SYSTEM EPHEMERIS",
                                    color = Color(0xFF00E5FF),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                                Text(
                                    text = "${currentBodies.size} OBJECTS",
                                    color = Color(0xFF64748B),
                                    fontSize = 9.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))

                            // Header Row
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFF131C2E), RoundedCornerShape(4.dp))
                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(text = "BODY", color = Color(0xFF94A3B8), fontSize = 8.5.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.weight(1.2f))
                                Text(text = "EARTH DIST", color = Color(0xFF94A3B8), fontSize = 8.5.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.weight(1f), textAlign = TextAlign.End)
                                Text(text = "SUN DIST", color = Color(0xFF94A3B8), fontSize = 8.5.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.weight(1f), textAlign = TextAlign.End)
                                Text(text = "VELOCITY", color = Color(0xFF94A3B8), fontSize = 8.5.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.weight(1f), textAlign = TextAlign.End)
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                currentBodies.take(12).forEach { body ->
                                    val isSel = body.id == selectedBodyId
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(if (isSel) Color(0xFF00E5FF).copy(alpha = 0.15f) else Color.Transparent)
                                            .clickable {
                                                onHapticFeedback()
                                                selectedBodyId = body.id
                                                webViewRef?.evaluateJavascript(
                                                    "if (window.focusOn) { window.focusOn('${body.id}'); }",
                                                    null
                                                )
                                            }
                                            .padding(horizontal = 6.dp, vertical = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(modifier = Modifier.weight(1.2f), verticalAlignment = Alignment.CenterVertically) {
                                            Text(text = body.symbol, fontSize = 11.sp)
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = body.name,
                                                color = if (isSel) Color(0xFF00E5FF) else Color(0xFFE2E8F0),
                                                fontSize = 10.sp,
                                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal
                                            )
                                        }
                                        Text(
                                            text = "${String.format(Locale.US, "%.2f", body.distanceEarthAu)} AU",
                                            color = Color(0xFFCBD5E1),
                                            fontSize = 9.sp,
                                            fontFamily = FontFamily.Monospace,
                                            modifier = Modifier.weight(1f),
                                            textAlign = TextAlign.End
                                        )
                                        Text(
                                            text = "${String.format(Locale.US, "%.2f", body.distanceSunAu)} AU",
                                            color = Color(0xFFFFB74D),
                                            fontSize = 9.sp,
                                            fontFamily = FontFamily.Monospace,
                                            modifier = Modifier.weight(1f),
                                            textAlign = TextAlign.End
                                        )
                                        Text(
                                            text = "${String.format(Locale.US, "%.1f", body.orbitalSpeedKmS)} km/s",
                                            color = Color(0xFF4ADE80),
                                            fontSize = 9.sp,
                                            fontFamily = FontFamily.Monospace,
                                            modifier = Modifier.weight(1f),
                                            textAlign = TextAlign.End
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Planetary Mechanics Guide
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF070B14)),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF1E293B))
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = "KEPLERIAN ORBITAL DYNAMICS & SCALE",
                                color = Color(0xFF94A3B8),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "• 1 Astronomical Unit (AU) = 149,597,870.7 km (mean Earth-Sun distance)\n" +
                                        "• Speed of Light (c) = 299,792.458 km/s (Earth light-time: ~499s / 8.3 min)\n" +
                                        "• Kepler's 3rd Law: T² ∝ a³ (Orbital period squared proportional to distance cubed)\n" +
                                        "• Interactive gestures: Drag to pitch & yaw, pinch to zoom, tap any body to focus.",
                                color = Color(0xFF64748B),
                                fontSize = 9.sp,
                                lineHeight = 13.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            webViewRef?.destroy()
            webViewRef = null
        }
    }
}

private fun JSONObjectStringEscape(json: String): String {
    return json.replace("\\", "\\\\")
        .replace("'", "\\'")
        .replace("\n", "\\n")
        .replace("\r", "")
        .let { "'$it'" }
}
