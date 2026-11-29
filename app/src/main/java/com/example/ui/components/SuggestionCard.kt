package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.SuggestionCardData
import com.example.data.model.TravelOptionItem
import com.example.data.model.TravelWeatherContext
import com.example.ui.theme.*

/**
 * SuggestionCard: Displays structured travel options (train/flight/cab), live destination weather context,
 * armed device alarms, and one-tap action triggers retrieved by the AI after a successful decision-making flow.
 */
@Composable
fun SuggestionCard(
    suggestionData: SuggestionCardData,
    modifier: Modifier = Modifier,
    onExecuteAction: (actionType: String, payload: String) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    var selectedCategoryFilter by remember { mutableStateOf("ALL") }
    var isWeatherExpanded by remember { mutableStateOf(true) }

    val categories = remember(suggestionData.travelOptions) {
        val list = mutableListOf("ALL")
        suggestionData.travelOptions.forEach {
            if (!list.contains(it.category)) list.add(it.category)
        }
        list
    }

    val filteredOptions = remember(selectedCategoryFilter, suggestionData.travelOptions) {
        if (selectedCategoryFilter == "ALL") {
            suggestionData.travelOptions
        } else {
            suggestionData.travelOptions.filter { it.category == selectedCategoryFilter }
        }
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("travel_suggestion_card")
            .clip(RoundedCornerShape(16.dp))
            .border(
                BorderStroke(
                    1.5.dp,
                    Brush.horizontalGradient(listOf(NeonCyan, NeonPurple.copy(alpha = 0.8f), NeonEmerald))
                ),
                RoundedCornerShape(16.dp)
            ),
        colors = CardDefaults.cardColors(containerColor = CyberDarkSurface.copy(alpha = 0.98f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            // 1. Header Banner & Destination Indicator
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(NeonCyan.copy(alpha = 0.15f))
                            .border(1.dp, NeonCyan, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Navigation,
                            contentDescription = "Travel Suggestions",
                            tint = NeonCyan,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Column {
                        Text(
                            text = suggestionData.title,
                            color = NeonCyan,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 0.8.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${suggestionData.destination} • ${suggestionData.scheduledTime}",
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = NeonEmerald.copy(alpha = 0.15f),
                    border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.6f))
                ) {
                    Text(
                        text = "AI DECISION",
                        color = NeonEmerald,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                    )
                }
            }

            // 2. Armed Device Alarms Banner
            if (suggestionData.alarmsArmed.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = CyberBlack.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, NeonAmber.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AlarmOn,
                            contentDescription = "Armed Alarms",
                            tint = NeonAmber,
                            modifier = Modifier.size(16.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Device AlarmManager Synchronized:",
                                color = NeonAmber,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                            suggestionData.alarmsArmed.forEach { alarmStr ->
                                Text(
                                    text = "• $alarmStr",
                                    color = Color.White.copy(alpha = 0.9f),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }

            // 3. Destination Weather Context Card
            if (suggestionData.weatherContext != null) {
                Spacer(modifier = Modifier.height(10.dp))
                DestinationWeatherBanner(
                    weather = suggestionData.weatherContext,
                    isExpanded = isWeatherExpanded,
                    onToggleExpand = { isWeatherExpanded = !isWeatherExpanded },
                    onViewFullWeather = {
                        onExecuteAction("OPEN_WEATHER", suggestionData.destination)
                    }
                )
            }

            // 4. Category Filter Tabs (TRAIN / FLIGHT / CAB / ALL)
            if (categories.size > 1) {
                Spacer(modifier = Modifier.height(10.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(categories) { cat ->
                        val isSelected = cat == selectedCategoryFilter
                        val catLabel = when (cat) {
                            "TRAIN" -> "🚆 Trains"
                            "FLIGHT" -> "✈️ Flights"
                            "CAB" -> "🚕 Cabs"
                            "BUS" -> "🚌 Buses"
                            else -> "⚡ All Modes"
                        }
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { selectedCategoryFilter = cat },
                            shape = RoundedCornerShape(8.dp),
                            color = if (isSelected) NeonCyan.copy(alpha = 0.2f) else CyberBlack.copy(alpha = 0.5f),
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) NeonCyan else Color.White.copy(alpha = 0.15f)
                            )
                        ) {
                            Text(
                                text = catLabel,
                                color = if (isSelected) NeonCyan else Color.White.copy(alpha = 0.7f),
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // 5. Structured Travel Options List
            Spacer(modifier = Modifier.height(8.dp))
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                filteredOptions.forEach { option ->
                    TravelOptionItemCard(
                        option = option,
                        onBookOrLaunch = { appQuery ->
                            onExecuteAction("OPEN_APP", appQuery)
                        }
                    )
                }
            }

            // 6. Decision Engine Internal Rationale (Expandable Step-by-Step Reasoner)
            if (suggestionData.rationale != null) {
                Spacer(modifier = Modifier.height(10.dp))
                DecisionRationaleCard(
                    rationale = suggestionData.rationale,
                    initiallyExpanded = false
                )
            }

            // 7. Direct One-Tap Quick Actions
            if (suggestionData.quickActions.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "ONE-TAP ACTIONS",
                    color = Color.White.copy(alpha = 0.5f),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(suggestionData.quickActions) { btn ->
                        OutlinedButton(
                            onClick = { onExecuteAction(btn.actionType, btn.payload) },
                            modifier = Modifier
                                .height(32.dp)
                                .testTag("action_btn_${btn.actionType}"),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = CyberBlack.copy(alpha = 0.6f),
                                contentColor = NeonCyan
                            ),
                            border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.4f)),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = btn.label,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Individual Travel Option Item Card (Train, Flight, Cab, Bus)
 */
@Composable
fun TravelOptionItemCard(
    option: TravelOptionItem,
    modifier: Modifier = Modifier,
    onBookOrLaunch: (appQuery: String) -> Unit = {}
) {
    val categoryColor = when (option.category) {
        "TRAIN" -> NeonCyan
        "FLIGHT" -> NeonPurple
        "CAB" -> NeonAmber
        "BUS" -> NeonEmerald
        else -> NeonCyan
    }

    val categoryIcon = when (option.category) {
        "TRAIN" -> Icons.Default.DirectionsTransit
        "FLIGHT" -> Icons.Default.Flight
        "CAB" -> Icons.Default.LocalTaxi
        "BUS" -> Icons.Default.DirectionsBus
        else -> Icons.Default.DirectionsCar
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .border(
                BorderStroke(
                    1.dp,
                    if (option.isRecommended) categoryColor.copy(alpha = 0.7f) else Color.White.copy(alpha = 0.1f)
                ),
                RoundedCornerShape(12.dp)
            ),
        color = CyberBlack.copy(alpha = 0.65f)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            // Row 1: Title, Category & Recommended Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = categoryIcon,
                        contentDescription = option.category,
                        tint = categoryColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = option.title,
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (option.isRecommended) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = categoryColor.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, categoryColor)
                    ) {
                        Text(
                            text = "TOP PICK",
                            color = categoryColor,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            // Row 2: Timings, Duration & Price Estimate
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = option.departureTime,
                        color = Color.White.copy(alpha = 0.9f),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "To",
                        tint = Color.White.copy(alpha = 0.5f),
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = option.arrivalTime,
                        color = Color.White.copy(alpha = 0.9f),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = "(${option.duration})",
                        color = Color.White.copy(alpha = 0.5f),
                        fontSize = 11.sp
                    )
                }

                Text(
                    text = option.priceEstimate,
                    color = NeonEmerald,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
            }

            // Row 3: Subtitle / Reason
            if (option.subtitle.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = option.subtitle,
                    color = Color.White.copy(alpha = 0.65f),
                    fontSize = 10.sp,
                    lineHeight = 13.sp
                )
            }

            // Row 4: Highlights & Direct Book Button
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Highlight tags
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    option.highlights.take(2).forEach { highlight ->
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = Color.White.copy(alpha = 0.06f)
                        ) {
                            Text(
                                text = "✓ $highlight",
                                color = Color.White.copy(alpha = 0.7f),
                                fontSize = 9.sp,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                                maxLines = 1
                            )
                        }
                    }
                }

                // Booking Button
                val bookLabel = when (option.category) {
                    "TRAIN" -> "IRCTC"
                    "FLIGHT" -> "Flights"
                    "CAB" -> "Book Cab"
                    "BUS" -> "RedBus"
                    else -> "Book"
                }

                Button(
                    onClick = { onBookOrLaunch(option.bookingAppQuery) },
                    modifier = Modifier.height(26.dp),
                    shape = RoundedCornerShape(6.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = categoryColor.copy(alpha = 0.2f),
                        contentColor = categoryColor
                    ),
                    border = BorderStroke(1.dp, categoryColor.copy(alpha = 0.6f)),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(text = bookLabel, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = "Open App",
                            modifier = Modifier.size(10.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Destination Weather Context Banner
 */
@Composable
fun DestinationWeatherBanner(
    weather: TravelWeatherContext,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onViewFullWeather: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .border(1.dp, NeonCyan.copy(alpha = 0.3f), RoundedCornerShape(12.dp)),
        color = CyberBlack.copy(alpha = 0.6f)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleExpand() },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(text = weather.conditionIcon, fontSize = 18.sp)
                    Column {
                        Text(
                            text = "${weather.destination} Weather • ${weather.tempDisplay}",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${weather.condition} • Feels like ${weather.feelsLike}",
                            color = Color.White.copy(alpha = 0.65f),
                            fontSize = 10.sp
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = NeonCyan.copy(alpha = 0.15f),
                        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = weather.aqiDisplay,
                            color = NeonCyan,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                    }

                    Icon(
                        imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = "Expand Weather",
                        tint = Color.White.copy(alpha = 0.6f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            AnimatedVisibility(
                visible = isExpanded,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(modifier = Modifier.padding(top = 8.dp)) {
                    Divider(color = Color.White.copy(alpha = 0.1f), thickness = 0.5.dp)
                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.WaterDrop,
                                contentDescription = "Rain",
                                tint = NeonCyan,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "Rain Prob: ${weather.rainProbability}",
                                color = Color.White.copy(alpha = 0.7f),
                                fontSize = 10.sp
                            )
                        }

                        TextButton(
                            onClick = onViewFullWeather,
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                            modifier = Modifier.height(22.dp)
                        ) {
                            Text(
                                text = "Full Forecast →",
                                color = NeonCyan,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    if (weather.advisoryNote.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "💡 Travel Advisory: ${weather.advisoryNote}",
                            color = NeonAmber.copy(alpha = 0.9f),
                            fontSize = 10.sp,
                            lineHeight = 13.sp
                        )
                    }
                }
            }
        }
    }
}
