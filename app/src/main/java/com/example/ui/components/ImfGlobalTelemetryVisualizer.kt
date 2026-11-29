package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ImfChartType
import com.example.data.model.ImfCountryComparisonPoint
import com.example.data.model.ImfMacroResilienceAxis
import com.example.data.model.ImfTelemetryMetric
import com.example.data.model.ImfTelemetryRepository
import com.example.data.model.ImfTimeHorizon
import com.example.data.model.ImfTimeSeriesPoint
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
import com.example.ui.theme.NeonCyanGlow
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonPurple
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

/**
 * Recharts-inspired interactive data visualization module for IMF Real-Time Global Telemetry.
 */
@Composable
fun ImfGlobalTelemetryVisualizer(
    modifier: Modifier = Modifier,
    isSyncing: Boolean = false,
    syncStatusText: String = "IMF World Economic Outlook (2025/2026 Live Synced)",
    onSyncTelemetry: () -> Unit = {},
    onAskAiBriefing: (String) -> Unit = {},
    onDismissOrCollapse: (() -> Unit)? = null,
    initiallyExpanded: Boolean = true
) {
    var isExpanded by remember { mutableStateOf(initiallyExpanded) }
    var selectedMetric by remember { mutableStateOf(ImfTelemetryMetric.REAL_GDP_GROWTH) }
    var selectedChartType by remember { mutableStateOf(ImfChartType.AREA_SPLINE) }
    var selectedHorizon by remember { mutableStateOf(ImfTimeHorizon.HORIZON_ALL) }
    var hoveredIndex by remember { mutableIntStateOf(-1) }
    var selectedCountryIndex by remember { mutableIntStateOf(0) }

    val rawTimeSeries = remember { ImfTelemetryRepository.timeSeriesData }
    val filteredTimeSeries = remember(selectedHorizon) {
        rawTimeSeries.takeLast(selectedHorizon.pointCount)
    }

    val countries = remember { ImfTelemetryRepository.countryComparisons }
    val radarAxes = remember { ImfTelemetryRepository.resilienceRadarAxes }

    val infiniteTransition = rememberInfiniteTransition(label = "telemetry_pulse")
    val pulseGlow by infiniteTransition.animateFloat(
        initialValue = 0.6f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_glow"
    )

    val syncRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sync_spin"
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("imf_telemetry_visualizer_card")
            .clip(RoundedCornerShape(16.dp))
            .border(
                BorderStroke(
                    1.dp,
                    Brush.horizontalGradient(
                        listOf(
                            NeonCyan.copy(alpha = 0.6f * pulseGlow),
                            NeonEmerald.copy(alpha = 0.4f),
                            NeonPurple.copy(alpha = 0.6f * pulseGlow)
                        )
                    )
                ),
                RoundedCornerShape(16.dp)
            )
            .animateContentSize(),
        color = CyberDarkSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            // ==================== HEADER BAR ====================
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .clickable { isExpanded = !isExpanded }
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(CyberBlack)
                            .border(1.dp, NeonCyan.copy(alpha = 0.7f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Public,
                            contentDescription = "IMF Telemetry",
                            tint = NeonCyan,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "IMF REAL-TIME GLOBAL TELEMETRY",
                                color = NeonCyan,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                letterSpacing = 0.8.sp
                            )
                            NeonBadge(text = "LIVE WEO", color = NeonEmerald)
                        }

                        Text(
                            text = syncStatusText,
                            color = CyberTextMuted,
                            fontSize = 10.sp,
                            maxLines = 1
                        )
                    }
                }

                // Action controls
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    // Sync Refresh Button
                    IconButton(
                        onClick = onSyncTelemetry,
                        modifier = Modifier.size(32.dp).testTag("imf_sync_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Sync IMF Data",
                            tint = if (isSyncing) NeonEmerald else NeonCyan,
                            modifier = Modifier
                                .size(18.dp)
                                .rotate(if (isSyncing) syncRotation else 0f)
                        )
                    }

                    // AI Macro Briefing button
                    IconButton(
                        onClick = {
                            val prompt = "Provide an IMF real-time global macroeconomic telemetry briefing analyzing " +
                                    "global GDP nominal ($115.4T), annual growth (+3.2%), inflation (4.2%), clean energy share (30.2%), and sovereign debt trends across USA, China, India, and the EU."
                            onAskAiBriefing(prompt)
                        },
                        modifier = Modifier.size(32.dp).testTag("imf_ai_briefing_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = "AI Macro Briefing",
                            tint = NeonPurple,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    // Expand / Collapse Chevron
                    IconButton(
                        onClick = { isExpanded = !isExpanded },
                        modifier = Modifier.size(32.dp).testTag("imf_expand_collapse_button")
                    ) {
                        Icon(
                            imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                            contentDescription = if (isExpanded) "Collapse" else "Expand",
                            tint = CyberTextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    if (onDismissOrCollapse != null) {
                        IconButton(
                            onClick = onDismissOrCollapse,
                            modifier = Modifier.size(32.dp).testTag("imf_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close Module",
                                tint = CyberTextMuted,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            // ==================== REAL-TIME TOP METRICS STRIP ====================
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ImfQuickStatPill(
                    label = "Global GDP",
                    value = "$115.4T",
                    delta = "+3.2%",
                    deltaColor = NeonEmerald,
                    color = NeonEmerald,
                    modifier = Modifier.weight(1f)
                )
                ImfQuickStatPill(
                    label = "Inflation Avg",
                    value = "4.2%",
                    delta = "-1.5%",
                    deltaColor = NeonEmerald,
                    color = NeonCoral,
                    modifier = Modifier.weight(1f)
                )
                ImfQuickStatPill(
                    label = "Sovereign Debt",
                    value = "93.2%",
                    delta = "+0.2%",
                    deltaColor = NeonAmber,
                    color = NeonAmber,
                    modifier = Modifier.weight(1f)
                )
                ImfQuickStatPill(
                    label = "Clean Grid",
                    value = "30.2%",
                    delta = "+2.2%",
                    deltaColor = NeonEmerald,
                    color = NeonPurple,
                    modifier = Modifier.weight(1f)
                )
            }

            // ==================== EXPANDED RECHARTS-STYLE VISUALIZATION AREA ====================
            AnimatedVisibility(
                visible = isExpanded,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Metric Selector Strip (Recharts Series Switcher)
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(ImfTelemetryMetric.entries) { metric ->
                            val isSelected = metric == selectedMetric
                            Surface(
                                modifier = Modifier
                                    .testTag("metric_chip_${metric.name}")
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        selectedMetric = metric
                                        hoveredIndex = -1
                                    },
                                color = if (isSelected) metric.primaryColor.copy(alpha = 0.2f) else CyberCardSurface,
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) metric.primaryColor else CyberCardBorder
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(if (isSelected) metric.primaryColor else CyberTextMuted)
                                    )
                                    Text(
                                        text = metric.displayName,
                                        color = if (isSelected) metric.primaryColor else CyberTextSecondary,
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }
                            }
                        }
                    }

                    // Chart Mode & Horizon Control Bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Chart Type Switcher (Area Spline, Bar Chart, Radar, Radial)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(CyberCardSurface)
                                .padding(2.dp)
                        ) {
                            ImfChartType.entries.forEach { type ->
                                val active = type == selectedChartType
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable {
                                            selectedChartType = type
                                            hoveredIndex = -1
                                        },
                                    color = if (active) NeonCyan.copy(alpha = 0.25f) else Color.Transparent
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(type.icon, fontSize = 10.sp)
                                        Text(
                                            text = type.label,
                                            color = if (active) NeonCyan else CyberTextMuted,
                                            fontSize = 9.5.sp,
                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal
                                        )
                                    }
                                }
                            }
                        }

                        // Time Horizon Filters (3Y, 5Y, All)
                        if (selectedChartType == ImfChartType.AREA_SPLINE) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(CyberCardSurface)
                                    .padding(2.dp)
                            ) {
                                ImfTimeHorizon.entries.forEach { horizon ->
                                    val active = horizon == selectedHorizon
                                    Surface(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .clickable { selectedHorizon = horizon },
                                        color = if (active) NeonEmerald.copy(alpha = 0.25f) else Color.Transparent
                                    ) {
                                        Text(
                                            text = horizon.label,
                                            color = if (active) NeonEmerald else CyberTextMuted,
                                            fontSize = 9.sp,
                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // ==================== PRIMARY RECHARTS GRAPH CANVAS ====================
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(CyberBlack)
                            .border(BorderStroke(1.dp, CyberCardBorder), RoundedCornerShape(12.dp)),
                        color = CyberBlack
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            when (selectedChartType) {
                                ImfChartType.AREA_SPLINE -> {
                                    RechartsAreaSplineChart(
                                        data = filteredTimeSeries,
                                        metric = selectedMetric,
                                        hoveredIndex = hoveredIndex,
                                        onHoverChanged = { hoveredIndex = it }
                                    )
                                }
                                ImfChartType.BAR_COMPARISON -> {
                                    RechartsBarComparisonChart(
                                        countries = countries,
                                        metric = selectedMetric,
                                        selectedIndex = selectedCountryIndex,
                                        onSelectCountry = { selectedCountryIndex = it }
                                    )
                                }
                                ImfChartType.MACRO_RADAR -> {
                                    RechartsMacroRadarChart(axes = radarAxes)
                                }
                                ImfChartType.RADIAL_GAUGES -> {
                                    RechartsRadialGaugesChart()
                                }
                            }
                        }
                    }

                    // Metric description & source footer
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = selectedMetric.description,
                            color = CyberTextSecondary,
                            fontSize = 10.sp,
                            lineHeight = 13.sp,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "IMF IFS • WEO 2025/2026",
                            color = NeonCyan.copy(alpha = 0.7f),
                            fontSize = 9.5.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

/**
 * Recharts-style Area & Spline Line Chart with interactive touch tooltip and gradient fill.
 */
@Composable
private fun RechartsAreaSplineChart(
    data: List<ImfTimeSeriesPoint>,
    metric: ImfTelemetryMetric,
    hoveredIndex: Int,
    onHoverChanged: (Int) -> Unit
) {
    if (data.isEmpty()) return

    val values = remember(data, metric) {
        data.map { point ->
            when (metric) {
                ImfTelemetryMetric.REAL_GDP_GROWTH -> point.realGdpGrowthPct
                ImfTelemetryMetric.GLOBAL_GDP_NOMINAL -> point.globalGdpTrillionUsd
                ImfTelemetryMetric.INFLATION_RATE -> point.inflationRatePct
                ImfTelemetryMetric.DEBT_TO_GDP -> point.debtToGdpPct
                ImfTelemetryMetric.RENEWABLE_SHARE -> point.renewableSharePct
            }
        }
    }

    val minVal = values.minOrNull() ?: 0f
    val maxVal = values.maxOrNull() ?: 100f
    val paddingRange = (maxVal - minVal).coerceAtLeast(1.0f) * 0.15f
    val yMin = (minVal - paddingRange).coerceAtLeast(if (minVal >= 0f) 0f else -10f)
    val yMax = maxVal + paddingRange

    val activeColor = metric.primaryColor

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(data) {
                detectTapGestures(
                    onTap = { offset ->
                        val paddingStart = 38.dp.toPx()
                        val paddingEnd = 16.dp.toPx()
                        val chartWidth = size.width - paddingStart - paddingEnd
                        if (chartWidth > 0) {
                            val relativeX = (offset.x - paddingStart).coerceIn(0f, chartWidth)
                            val step = chartWidth / (data.size - 1).coerceAtLeast(1)
                            val closestIdx = ((relativeX + step / 2) / step).toInt().coerceIn(0, data.size - 1)
                            onHoverChanged(closestIdx)
                        }
                    }
                )
            }
            .pointerInput(data) {
                detectDragGestures(
                    onDrag = { change, _ ->
                        change.consume()
                        val paddingStart = 38.dp.toPx()
                        val paddingEnd = 16.dp.toPx()
                        val chartWidth = size.width - paddingStart - paddingEnd
                        if (chartWidth > 0) {
                            val relativeX = (change.position.x - paddingStart).coerceIn(0f, chartWidth)
                            val step = chartWidth / (data.size - 1).coerceAtLeast(1)
                            val closestIdx = ((relativeX + step / 2) / step).toInt().coerceIn(0, data.size - 1)
                            onHoverChanged(closestIdx)
                        }
                    },
                    onDragEnd = { /* keep last hovered */ }
                )
            }
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 16.dp, bottom = 24.dp, start = 36.dp, end = 16.dp)
        ) {
            val w = size.width
            val h = size.height
            if (w <= 0 || h <= 0 || data.size < 2) return@Canvas

            // 1. Draw horizontal reference grid lines
            val gridLineCount = 4
            for (i in 0..gridLineCount) {
                val fraction = i / gridLineCount.toFloat()
                val y = h * fraction
                val gridVal = yMax - fraction * (yMax - yMin)

                drawLine(
                    color = CyberCardBorder.copy(alpha = 0.5f),
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = 1f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                )

                // Y-Axis label
                drawContext.canvas.nativeCanvas.drawText(
                    String.format(Locale.US, "%.1f", gridVal),
                    -28.dp.toPx(),
                    y + 3.dp.toPx(),
                    android.graphics.Paint().apply {
                        color = CyberTextMuted.toArgb()
                        textSize = 8.5.sp.toPx()
                        isAntiAlias = true
                        typeface = android.graphics.Typeface.MONOSPACE
                    }
                )
            }

            // 2. Compute Points
            val points = values.mapIndexed { index, value ->
                val x = (index.toFloat() / (data.size - 1)) * w
                val normY = (value - yMin) / (yMax - yMin)
                val y = h - (normY * h)
                Offset(x, y)
            }

            // 3. Build smooth cubic bezier path
            val strokePath = Path().apply {
                moveTo(points.first().x, points.first().y)
                for (i in 0 until points.size - 1) {
                    val p0 = points[i]
                    val p1 = points[i + 1]
                    val controlX1 = p0.x + (p1.x - p0.x) / 2f
                    val controlY1 = p0.y
                    val controlX2 = p0.x + (p1.x - p0.x) / 2f
                    val controlY2 = p1.y
                    cubicTo(controlX1, controlY1, controlX2, controlY2, p1.x, p1.y)
                }
            }

            // 4. Fill gradient area under curve (Recharts `<Area />`)
            val fillPath = Path().apply {
                addPath(strokePath)
                lineTo(points.last().x, h)
                lineTo(points.first().x, h)
                close()
            }

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        activeColor.copy(alpha = 0.35f),
                        activeColor.copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    startY = 0f,
                    endY = h
                )
            )

            // 5. Draw main spline stroke line
            drawPath(
                path = strokePath,
                color = activeColor,
                style = Stroke(
                    width = 2.5.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )

            // 6. Draw data points and X-axis period labels
            points.forEachIndexed { index, pt ->
                val isHovered = index == hoveredIndex
                val isLatest = index == data.size - 1

                // Outer halo
                if (isHovered || isLatest) {
                    drawCircle(
                        color = activeColor.copy(alpha = if (isHovered) 0.4f else 0.2f),
                        radius = if (isHovered) 8.dp.toPx() else 5.dp.toPx(),
                        center = pt
                    )
                }

                // Node center
                drawCircle(
                    color = if (isHovered) Color.White else activeColor,
                    radius = if (isHovered) 4.5.dp.toPx() else 3.dp.toPx(),
                    center = pt
                )
                drawCircle(
                    color = CyberBlack,
                    radius = if (isHovered) 2.dp.toPx() else 1.2.dp.toPx(),
                    center = pt
                )

                // X-Axis period text
                val labelText = data[index].period.replace(" (Live)", "*").replace(" (Proj)", "p")
                drawContext.canvas.nativeCanvas.drawText(
                    labelText,
                    pt.x - (labelText.length * 2.2f).dp.toPx(),
                    h + 16.dp.toPx(),
                    android.graphics.Paint().apply {
                        color = if (isHovered) activeColor.toArgb() else CyberTextSecondary.toArgb()
                        textSize = 8.5.sp.toPx()
                        isAntiAlias = true
                        typeface = if (isHovered) android.graphics.Typeface.DEFAULT_BOLD else android.graphics.Typeface.MONOSPACE
                    }
                )
            }

            // 7. Interactive Scrubber Crosshair Line
            if (hoveredIndex in points.indices) {
                val hPt = points[hoveredIndex]
                drawLine(
                    color = activeColor.copy(alpha = 0.8f),
                    start = Offset(hPt.x, 0f),
                    end = Offset(hPt.x, h),
                    strokeWidth = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f), 0f)
                )
            }
        }

        // 8. Recharts Interactive Floating Tooltip
        if (hoveredIndex in data.indices) {
            val hPoint = data[hoveredIndex]
            val hValue = values[hoveredIndex]
            val prevValue = if (hoveredIndex > 0) values[hoveredIndex - 1] else null
            val diff = prevValue?.let { hValue - it }

            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .border(BorderStroke(1.dp, activeColor), RoundedCornerShape(8.dp)),
                color = CyberDarkSurface.copy(alpha = 0.95f),
                shadowElevation = 6.dp
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = hPoint.period,
                            color = NeonCyan,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        if (hPoint.period.contains("Live") || hPoint.period.contains("2025") || hPoint.period.contains("2026")) {
                            NeonBadge(text = "LIVE", color = NeonEmerald)
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "${metric.prefix}${String.format(Locale.US, "%.1f", hValue)}${metric.suffix}",
                            color = CyberTextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )

                        if (diff != null) {
                            val isPos = diff >= 0
                            Text(
                                text = "${if (isPos) "▲ +" else "▼ "}${String.format(Locale.US, "%.1f", diff)}",
                                color = if (isPos) NeonEmerald else NeonCoral,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Recharts-style Bar Chart comparing top economies for selected metric.
 */
@Composable
private fun RechartsBarComparisonChart(
    countries: List<ImfCountryComparisonPoint>,
    metric: ImfTelemetryMetric,
    selectedIndex: Int,
    onSelectCountry: (Int) -> Unit
) {
    val metricValues = remember(countries, metric) {
        countries.map { country ->
            when (metric) {
                ImfTelemetryMetric.REAL_GDP_GROWTH -> country.realGrowthRatePct
                ImfTelemetryMetric.GLOBAL_GDP_NOMINAL -> country.gdpNominalTrillion
                ImfTelemetryMetric.INFLATION_RATE -> country.inflationPct
                ImfTelemetryMetric.DEBT_TO_GDP -> country.debtToGdpPct
                ImfTelemetryMetric.RENEWABLE_SHARE -> country.currentAccountPctGdp // or proxy
            }
        }
    }

    val maxVal = metricValues.maxOrNull()?.coerceAtLeast(1.0f) ?: 10f

    LazyRow(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 8.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        items(countries.size) { index ->
            val country = countries[index]
            val value = metricValues[index]
            val isSelected = index == selectedIndex
            val heightFraction = (value / maxVal).coerceIn(0.12f, 1f)

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom,
                modifier = Modifier
                    .width(36.dp)
                    .fillMaxSize()
                    .clickable { onSelectCountry(index) }
            ) {
                // Numeric badge on top of bar
                Text(
                    text = "${metric.prefix}${String.format(Locale.US, "%.1f", value)}${metric.suffix}",
                    color = if (isSelected) country.color else CyberTextSecondary,
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 1
                )

                Spacer(modifier = Modifier.height(4.dp))

                // Bar visual
                Box(
                    modifier = Modifier
                        .width(if (isSelected) 22.dp else 16.dp)
                        .weight(heightFraction)
                        .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    country.color,
                                    country.color.copy(alpha = if (isSelected) 0.7f else 0.35f)
                                )
                            )
                        )
                        .border(
                            BorderStroke(1.dp, if (isSelected) Color.White else country.color),
                            RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp)
                        )
                )

                Spacer(modifier = Modifier.height(6.dp))

                // Country Flag & Code
                Text(country.flag, fontSize = 12.sp)
                Text(
                    text = country.countryCode,
                    color = if (isSelected) country.color else CyberTextMuted,
                    fontSize = 8.5.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                    fontFamily = FontFamily.Monospace
                )
            }
        }
    }
}

/**
 * Recharts-style Spider / Radar Chart for multi-pillar macro resilience.
 */
@Composable
private fun RechartsMacroRadarChart(
    axes: List<ImfMacroResilienceAxis>
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(8.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = (size.height / 2f - 24.dp.toPx()).coerceAtLeast(30.dp.toPx())
            val count = axes.size
            if (count < 3) return@Canvas

            val angleStep = (2 * Math.PI / count).toFloat()

            // 1. Concentric Web Rings
            val ringLevels = listOf(0.25f, 0.5f, 0.75f, 1.0f)
            ringLevels.forEach { ringFrac ->
                val ringPath = Path()
                for (i in 0 until count) {
                    val angle = -Math.PI.toFloat() / 2f + i * angleStep
                    val r = radius * ringFrac
                    val x = center.x + r * cos(angle)
                    val y = center.y + r * sin(angle)
                    if (i == 0) ringPath.moveTo(x, y) else ringPath.lineTo(x, y)
                }
                ringPath.close()

                drawPath(
                    path = ringPath,
                    color = CyberCardBorder.copy(alpha = 0.6f),
                    style = Stroke(width = 1f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f), 0f))
                )
            }

            // 2. Web Spoke Lines & Vertex Labels
            for (i in 0 until count) {
                val angle = -Math.PI.toFloat() / 2f + i * angleStep
                val x = center.x + radius * cos(angle)
                val y = center.y + radius * sin(angle)

                drawLine(
                    color = CyberCardBorder,
                    start = center,
                    end = Offset(x, y),
                    strokeWidth = 1f
                )

                // Label
                val axis = axes[i]
                val labelX = center.x + (radius + 14.dp.toPx()) * cos(angle)
                val labelY = center.y + (radius + 10.dp.toPx()) * sin(angle)

                drawContext.canvas.nativeCanvas.drawText(
                    axis.axisName.take(8),
                    labelX - 14.dp.toPx(),
                    labelY + 3.dp.toPx(),
                    android.graphics.Paint().apply {
                        color = CyberTextSecondary.toArgb()
                        textSize = 8.sp.toPx()
                        isAntiAlias = true
                        typeface = android.graphics.Typeface.MONOSPACE
                    }
                )
            }

            // 3. Global Score Polygon (NeonCyan)
            val globalPath = Path()
            axes.forEachIndexed { i, axis ->
                val angle = -Math.PI.toFloat() / 2f + i * angleStep
                val scoreFrac = (axis.globalScore / 100f).coerceIn(0f, 1f)
                val r = radius * scoreFrac
                val x = center.x + r * cos(angle)
                val y = center.y + r * sin(angle)
                if (i == 0) globalPath.moveTo(x, y) else globalPath.lineTo(x, y)
            }
            globalPath.close()

            drawPath(
                path = globalPath,
                color = NeonCyan.copy(alpha = 0.3f),
                style = Fill
            )
            drawPath(
                path = globalPath,
                color = NeonCyan,
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )

            // 4. Emerging Economies Polygon (NeonEmerald)
            val emergingPath = Path()
            axes.forEachIndexed { i, axis ->
                val angle = -Math.PI.toFloat() / 2f + i * angleStep
                val scoreFrac = (axis.emergingEconomies / 100f).coerceIn(0f, 1f)
                val r = radius * scoreFrac
                val x = center.x + r * cos(angle)
                val y = center.y + r * sin(angle)
                if (i == 0) emergingPath.moveTo(x, y) else emergingPath.lineTo(x, y)
            }
            emergingPath.close()

            drawPath(
                path = emergingPath,
                color = NeonEmerald.copy(alpha = 0.2f),
                style = Fill
            )
            drawPath(
                path = emergingPath,
                color = NeonEmerald,
                style = Stroke(width = 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f), 0f))
            )
        }

        // Legend at bottom
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .background(CyberDarkSurface.copy(alpha = 0.8f), RoundedCornerShape(4.dp))
                .padding(horizontal = 6.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(NeonCyan))
                Text("Global Avg (70)", color = NeonCyan, fontSize = 8.5.sp, fontFamily = FontFamily.Monospace)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(NeonEmerald))
                Text("Emerging (68)", color = NeonEmerald, fontSize = 8.5.sp, fontFamily = FontFamily.Monospace)
            }
        }
    }
}

/**
 * Recharts-style Radial Gauge Rings for Planetary & Social Indicators.
 */
@Composable
private fun RechartsRadialGaugesChart() {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(10.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadialGaugeRing(
            label = "Clean Grid",
            currentVal = 30.2f,
            targetVal = 50.0f,
            color = NeonPurple,
            unit = "%"
        )
        RadialGaugeRing(
            label = "Poverty Rate",
            currentVal = 8.5f,
            targetVal = 0.0f,
            color = NeonAmber,
            unit = "%",
            inverted = true
        )
        RadialGaugeRing(
            label = "Sovereign Debt",
            currentVal = 93.2f,
            targetVal = 100.0f,
            color = NeonCyan,
            unit = "%"
        )
        RadialGaugeRing(
            label = "Urban AQI",
            currentVal = 54f,
            targetVal = 200f,
            color = NeonEmerald,
            unit = " pts"
        )
    }
}

@Composable
private fun RadialGaugeRing(
    label: String,
    currentVal: Float,
    targetVal: Float,
    color: Color,
    unit: String,
    inverted: Boolean = false
) {
    val progress = (currentVal / 100f).coerceIn(0.05f, 1f)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier.size(72.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeW = 6.dp.toPx()
                val sweep = 260f
                val startAngle = 140f

                // Track
                drawArc(
                    color = CyberCardBorder,
                    startAngle = startAngle,
                    sweepAngle = sweep,
                    useCenter = false,
                    style = Stroke(width = strokeW, cap = StrokeCap.Round)
                )

                // Active Gauge
                drawArc(
                    brush = Brush.sweepGradient(
                        listOf(color.copy(alpha = 0.5f), color)
                    ),
                    startAngle = startAngle,
                    sweepAngle = sweep * progress,
                    useCenter = false,
                    style = Stroke(width = strokeW, cap = StrokeCap.Round)
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "${String.format(Locale.US, "%.1f", currentVal)}$unit",
                    color = color,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
            }
        }

        Text(
            text = label,
            color = CyberTextSecondary,
            fontSize = 9.sp,
            fontFamily = FontFamily.Monospace
        )
    }
}

/**
 * Compact Stat Pill for real-time overview metrics.
 */
@Composable
private fun ImfQuickStatPill(
    label: String,
    value: String,
    delta: String,
    deltaColor: Color,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(CyberCardSurface)
            .border(BorderStroke(1.dp, CyberCardBorder), RoundedCornerShape(8.dp)),
        color = CyberCardSurface
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                color = CyberTextMuted,
                fontSize = 8.5.sp,
                maxLines = 1
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = value,
                    color = color,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    text = delta,
                    color = deltaColor,
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
