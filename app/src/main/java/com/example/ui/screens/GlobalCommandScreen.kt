package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Factory
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.ClimateData
import com.example.data.model.CurrencyRate
import com.example.data.model.NewsArticle
import com.example.data.model.RegionalTelemetryData
import com.example.data.model.StockIndex
import com.example.data.model.WorldMacroTelemetryData
import com.example.data.repository.CommandCenterRepository
import com.example.ui.InshakeViewModel
import com.example.ui.components.CyberCard
import com.example.ui.components.ImfGlobalTelemetryVisualizer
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
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun GlobalCommandScreen(
    viewModel: InshakeViewModel,
    modifier: Modifier = Modifier
) {
    val selectedCountry by viewModel.selectedCountry.collectAsState()
    val newsList by viewModel.newsList.collectAsState()
    val selectedNewsCategory by viewModel.selectedNewsCategory.collectAsState()
    val newsSearchQuery by viewModel.newsSearchQuery.collectAsState()
    val isNewsLoading by viewModel.isNewsLoading.collectAsState()
    val regionalDataList by viewModel.filteredRegionalList.collectAsState()
    val selectedRegional by viewModel.selectedRegionalData.collectAsState()
    val searchQuery by viewModel.searchStateQuery.collectAsState()
    val regionalCountryFilter by viewModel.selectedRegionalCountryFilter.collectAsState()
    val isSyncingMarketData by viewModel.isSyncingMarketData.collectAsState()
    val lastMarketSyncTimestamp by viewModel.lastMarketSyncTimestamp.collectAsState()
    val isSyncingTelemetry by viewModel.isSyncingLiveTelemetry.collectAsState()
    val liveTelemetryStatus by viewModel.liveTelemetrySyncStatus.collectAsState()

    var subTab by remember { mutableStateOf(0) } // 0: Global News, 1: Climate, AQI & Socio-Economic Matrix, 2: Forex & Stocks
    var selectedArticleForDetail by remember { mutableStateOf<NewsArticle?>(null) }
    var showCountryPickerModal by remember { mutableStateOf(false) }
    var countrySearchFilter by remember { mutableStateOf("") }

    val context = LocalContext.current

    val newsCategories = remember {
        listOf(
            "Top news",
            "Global",
            "India",
            "Sports",
            "Adventure",
            "Technology",
            "Business",
            "Science",
            "Health",
            "Entertainment",
            "Space & Defense"
        )
    }

    androidx.compose.runtime.LaunchedEffect(subTab) {
        if (subTab == 0) {
            viewModel.refreshGlobalNews()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(CyberBlack)
    ) {
        // Top Header
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = CyberDarkSurface,
            border = BorderStroke(1.dp, CyberCardBorder)
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Public,
                            contentDescription = null,
                            tint = NeonCyan,
                            modifier = Modifier.size(22.dp)
                        )
                        Column {
                            Text(
                                text = "GLOBAL COMMAND CENTER",
                                color = NeonCyan,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                letterSpacing = 1.sp
                            )
                            Text(
                                text = "World Bank • IMF Telemetry • All Nations & State Matrix",
                                color = CyberTextSecondary,
                                fontSize = 10.5.sp
                            )
                        }
                    }

                    // Button to open all countries selector
                    OutlinedButton(
                        onClick = { showCountryPickerModal = true },
                        modifier = Modifier
                            .testTag("global_all_countries_picker_button")
                            .height(34.dp),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.8f)),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = CyberCardSurface)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Language,
                            contentDescription = null,
                            tint = NeonCyan,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (selectedCountry != "Global") selectedCountry.take(10).uppercase() else "ALL NATIONS",
                            color = NeonCyan,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Sub Navigation Tabs
        TabRow(
            selectedTabIndex = subTab,
            containerColor = CyberDarkSurface,
            contentColor = NeonCyan,
            indicator = { tabPositions ->
                TabRowDefaults.SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(tabPositions[subTab]),
                    color = NeonCyan
                )
            }
        ) {
            Tab(
                selected = subTab == 0,
                onClick = { subTab = 0 },
                text = { Text("GLOBAL NEWS", fontSize = 11.5.sp, fontWeight = FontWeight.Bold) }
            )
            Tab(
                selected = subTab == 1,
                onClick = { subTab = 1 },
                text = { Text("CLIMATE & AQI / GDP", fontSize = 11.5.sp, fontWeight = FontWeight.Bold) }
            )
            Tab(
                selected = subTab == 2,
                onClick = { subTab = 2 },
                text = { Text("FOREX & STOCKS", fontSize = 11.5.sp, fontWeight = FontWeight.Bold) }
            )
            Tab(
                selected = subTab == 3,
                onClick = { subTab = 3 },
                text = { Text("🏠 SMART IoT", fontSize = 11.5.sp, fontWeight = FontWeight.Bold) }
            )
            Tab(
                selected = subTab == 4,
                onClick = { subTab = 4 },
                text = { Text("🛰️ GLOBAL TELEMETRY", fontSize = 11.5.sp, fontWeight = FontWeight.Bold) }
            )
        }

        when (subTab) {
            4 -> {
                GlobalSatelliteNetworkTelemetryView(viewModel = viewModel, modifier = Modifier.fillMaxSize().padding(12.dp))
            }
            3 -> {
                SmartIotControllerView(viewModel = viewModel, modifier = Modifier.fillMaxSize().padding(12.dp))
            }
            0 -> {
                // ==================== GLOBAL NEWS SECTION ====================
                Column(modifier = Modifier.fillMaxSize()) {
                    // 1. Topic Search Bar
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = CyberDarkSurface,
                        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Search News",
                                tint = NeonCyan,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            androidx.compose.foundation.text.BasicTextField(
                                value = newsSearchQuery,
                                onValueChange = { viewModel.setNewsSearchQuery(it) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("news_topic_search_input"),
                                textStyle = androidx.compose.ui.text.TextStyle(color = CyberTextPrimary, fontSize = 12.5.sp),
                                singleLine = true,
                                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                    imeAction = androidx.compose.ui.text.input.ImeAction.Search
                                ),
                                keyboardActions = androidx.compose.foundation.text.KeyboardActions(
                                    onSearch = { viewModel.searchNewsTopic() }
                                ),
                                decorationBox = { innerTextField ->
                                    if (newsSearchQuery.isEmpty()) {
                                        Text(
                                            text = "Search news topic (e.g. AI, Space, Cricket, Markets, Haryanvi...)",
                                            color = CyberTextMuted,
                                            fontSize = 11.5.sp
                                        )
                                    }
                                    innerTextField()
                                }
                            )
                            if (newsSearchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = {
                                        viewModel.setNewsSearchQuery("")
                                        viewModel.searchNewsTopic()
                                    },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Clear search",
                                        tint = CyberTextMuted,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Button(
                                onClick = { viewModel.searchNewsTopic() },
                                modifier = Modifier
                                    .height(30.dp)
                                    .testTag("submit_news_search_button"),
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp)
                            ) {
                                Text("SEARCH", color = CyberBlack, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    // 2. Category Chips Bar
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(newsCategories) { category ->
                            val isSelected = category.equals(selectedNewsCategory, ignoreCase = true)
                            Surface(
                                modifier = Modifier
                                    .testTag("news_category_$category")
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { viewModel.selectNewsCategory(category) },
                                color = if (isSelected) NeonCyan.copy(alpha = 0.25f) else CyberDarkSurface,
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) NeonCyan else CyberCardBorder
                                )
                            ) {
                                Text(
                                    text = category,
                                    color = if (isSelected) NeonCyan else CyberTextSecondary,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }

                    // 3. Country Picker Strip
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(CommandCenterRepository.availableCountries) { (country, flag) ->
                            val isSelected = country.equals(selectedCountry, ignoreCase = true)
                            Surface(
                                modifier = Modifier
                                    .testTag("news_country_$country")
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { viewModel.selectCountry(country) },
                                color = if (isSelected) NeonCyan.copy(alpha = 0.2f) else CyberCardSurface,
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) NeonCyan else CyberCardBorder
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text(flag, fontSize = 13.sp)
                                    Text(
                                        text = country,
                                        color = if (isSelected) NeonCyan else CyberTextPrimary,
                                        fontSize = 11.5.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }

                    // 4. Global News Control & Sync Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            NeonBadge(text = "GLOBAL NEWS STREAM", color = NeonCyan)
                            NeonBadge(text = selectedNewsCategory.uppercase(), color = NeonEmerald)
                            Text(
                                text = selectedCountry.uppercase(),
                                color = CyberTextSecondary,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Button(
                                onClick = { viewModel.refreshGlobalNews() },
                                modifier = Modifier
                                    .height(32.dp)
                                    .testTag("refresh_live_news_button"),
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = CyberCardSurface),
                                border = BorderStroke(1.dp, NeonCyan),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = NeonCyan, modifier = Modifier.size(13.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("REFRESH", color = NeonCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }

                            Button(
                                onClick = {
                                    viewModel.handleUserMessage("Provide a comprehensive live global news briefing on the latest breaking $selectedNewsCategory news in $selectedCountry.")
                                    viewModel.selectTab(0)
                                },
                                modifier = Modifier
                                    .height(32.dp)
                                    .testTag("ai_live_news_briefing_button"),
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                            ) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = "AI News", tint = CyberBlack, modifier = Modifier.size(13.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("AI BRIEFING", color = CyberBlack, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    // 5. News List / Loading State
                    if (isNewsLoading || newsList.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator(
                                    color = NeonCyan,
                                    modifier = Modifier.size(28.dp),
                                    strokeWidth = 2.dp
                                )
                                Text(
                                    text = "FETCHING LIVE ${selectedNewsCategory.uppercase()} NEWS FOR ${selectedCountry.uppercase()}...",
                                    color = NeonCyan,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                                Text(
                                    text = "Connecting live to Google News RSS feeds & Global News Networks",
                                    color = CyberTextMuted,
                                    fontSize = 10.sp
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(bottom = 20.dp)
                        ) {
                            items(newsList) { article ->
                                NewsCard(
                                    article = article,
                                    onClick = { selectedArticleForDetail = article }
                                )
                            }
                        }
                    }
                }
            }

            1 -> {
                // ==================== CLIMATE, AQI & SOCIO-ECONOMIC MATRIX ====================
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    // Live Sync & Telemetry Status Banner
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 6.dp),
                        shape = RoundedCornerShape(10.dp),
                        color = CyberDarkSurface,
                        border = BorderStroke(1.dp, if (isSyncingTelemetry) NeonEmerald else CyberCardBorder)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(if (isSyncingTelemetry) NeonAmber else NeonEmerald)
                                    )
                                    Text(
                                        text = "LIVE IMF WEO & OPEN-METEO SYNC",
                                        color = NeonEmerald,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }
                                Text(
                                    text = liveTelemetryStatus,
                                    color = CyberTextMuted,
                                    fontSize = 9.5.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            }

                            Button(
                                onClick = { viewModel.syncLiveTelemetryData() },
                                enabled = !isSyncingTelemetry,
                                modifier = Modifier
                                    .testTag("sync_telemetry_live_button")
                                    .height(30.dp),
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isSyncingTelemetry) CyberCardSurface else NeonEmerald.copy(alpha = 0.25f),
                                    contentColor = NeonEmerald
                                ),
                                border = BorderStroke(1.dp, NeonEmerald),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                            ) {
                                if (isSyncingTelemetry) {
                                    CircularProgressIndicator(
                                        color = NeonEmerald,
                                        modifier = Modifier.size(12.dp),
                                        strokeWidth = 1.5.dp
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("SYNCING...", fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.Refresh,
                                        contentDescription = "Sync",
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("SYNC NOW", fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    // Search and Filter Bar for States / Provinces / Countries
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { viewModel.setSearchStateQuery(it) },
                        placeholder = {
                            Text(
                                "Search any state or country (e.g. Haryana, Texas, UP, Tokyo, Paris...)",
                                color = CyberTextMuted,
                                fontSize = 12.sp
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Search",
                                tint = NeonEmerald,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { viewModel.setSearchStateQuery("") }) {
                                    Icon(Icons.Default.Close, contentDescription = "Clear", tint = CyberTextMuted, modifier = Modifier.size(16.dp))
                                }
                            }
                        },
                        modifier = Modifier
                            .testTag("state_aqi_search_bar")
                            .fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = CyberCardSurface,
                            unfocusedContainerColor = CyberCardSurface,
                            focusedTextColor = CyberTextPrimary,
                            unfocusedTextColor = CyberTextPrimary,
                            focusedIndicatorColor = NeonEmerald,
                            unfocusedIndicatorColor = CyberCardBorder
                        ),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    // Country Filter Quick Chips
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val filterCountries = listOf(
                            "Global", "India", "United States", "United Kingdom", "Germany",
                            "Japan", "United Arab Emirates", "Canada", "Australia", "France", "China", "Saudi Arabia"
                        )
                        items(filterCountries) { c ->
                            val isSel = c.equals(regionalCountryFilter, ignoreCase = true)
                            val flag = CommandCenterRepository.availableCountries.find { it.first.equals(c, ignoreCase = true) }?.second ?: "🌐"
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { viewModel.selectRegionalCountryFilter(c) },
                                color = if (isSel) NeonEmerald.copy(alpha = 0.2f) else CyberDarkSurface,
                                border = BorderStroke(1.dp, if (isSel) NeonEmerald else CyberCardBorder)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(flag, fontSize = 12.sp)
                                    Text(
                                        text = c,
                                        color = if (isSel) NeonEmerald else CyberTextSecondary,
                                        fontSize = 11.sp,
                                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    val isGlobalSelected = regionalCountryFilter.equals("Global", ignoreCase = true)

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        if (isGlobalSelected && searchQuery.isBlank()) {
                            // Display Recharts-style IMF Real-Time Global Telemetry Visualizer
                            item {
                                ImfGlobalTelemetryVisualizer(
                                    isSyncing = isSyncingTelemetry,
                                    syncStatusText = liveTelemetryStatus,
                                    onSyncTelemetry = { viewModel.syncLiveTelemetryData() },
                                    onAskAiBriefing = { prompt ->
                                        viewModel.handleUserMessage(prompt)
                                        viewModel.selectTab(0)
                                    },
                                    initiallyExpanded = true
                                )
                            }

                            // Display the World Macro Telemetry (World Bank & IMF Real Data)
                            item {
                                GlobalWorldBankMacroCard(
                                    data = CommandCenterRepository.worldMacroData,
                                    onAskAi = {
                                        viewModel.handleUserMessage("Provide an executive strategic briefing on the latest World Bank and IMF global telemetry metrics including GDP trends, poverty rates, clean energy transitions, and urban AQI air quality benchmarks.")
                                        viewModel.selectTab(0)
                                    }
                                )
                            }
                        } else {
                            // Highlighted Selected State / Province Dossier
                            item {
                                StateTelemetryDetailCard(
                                    data = selectedRegional,
                                    isSyncing = isSyncingTelemetry,
                                    onSyncLive = { viewModel.syncLiveTelemetryData() },
                                    onAskAi = {
                                        viewModel.handleUserMessage("Give me a deep strategic briefing on ${selectedRegional.stateOrProvince}, ${selectedRegional.country}: including weather, AQI pollution trends, GDP per capita, poverty reduction rate, and industrial advantages.")
                                        viewModel.selectTab(0)
                                    },
                                    onBackToCountryOverview = {
                                        viewModel.selectCountryOverview()
                                    }
                                )
                            }
                        }

                        // State/Province Selection Header
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isGlobalSelected) "SELECT REGION TO INSPECT (${regionalDataList.size} STATES)"
                                    else "ALL STATES / PROVINCES OF ${regionalCountryFilter.uppercase()} (${regionalDataList.size})",
                                    color = NeonCyan,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )

                                if (!isGlobalSelected) {
                                    Text(
                                        text = "Country Filter Active",
                                        color = NeonEmerald,
                                        fontSize = 10.sp,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }
                            }
                        }

                        items(regionalDataList) { reg ->
                            val isSelected = reg.stateOrProvince == selectedRegional.stateOrProvince
                            RegionalListItemCard(
                                data = reg,
                                isSelected = isSelected,
                                onClick = { viewModel.selectRegionalItem(reg) }
                            )
                        }
                    }
                }
            }

            2 -> {
                // ==================== FOREX, STOCKS & 3D WORLD TELEMETRY ====================
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    // Sync & Live 2025 Data Header Card
                    item {
                        CyberCard(borderColor = NeonCyan) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Public,
                                            contentDescription = null,
                                            tint = NeonCyan,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "FOREX & STOCK TELEMETRY 2025",
                                            color = NeonCyan,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = FontFamily.Monospace
                                        )
                                    }
                                    NeonBadge("LIVE 2025 DATA", color = NeonEmerald)
                                }

                                Text(
                                    text = "Source: World Bank Open Data • IMF IFS • Interbank Exchange Feeds 2025",
                                    color = CyberTextSecondary,
                                    fontSize = 11.sp
                                )

                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(10.dp),
                                    color = CyberDarkSurface,
                                    border = BorderStroke(1.dp, CyberCardBorder)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "1 USD = ₹95.00 INR (Real 2025 Market Benchmark)",
                                                color = NeonEmerald,
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = lastMarketSyncTimestamp,
                                                color = CyberTextMuted,
                                                fontSize = 10.sp,
                                                fontFamily = FontFamily.Monospace
                                            )
                                        }

                                        Button(
                                            onClick = { viewModel.syncMarketData() },
                                            modifier = Modifier
                                                .testTag("sync_market_data_button")
                                                .height(36.dp),
                                            shape = RoundedCornerShape(8.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = NeonCyan)
                                        ) {
                                            if (isSyncingMarketData) {
                                                CircularProgressIndicator(
                                                    color = CyberBlack,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            } else {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Refresh,
                                                        contentDescription = "Sync",
                                                        tint = CyberBlack,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                    Text(
                                                        text = "SYNC NOW",
                                                        color = CyberBlack,
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 3D Animated World Hologram Canvas
                    item {
                        Cyber3DHologramTelemetryCard()
                    }

                    // Interactive Currency & Crypto Converter Calculator
                    item {
                        InteractiveCurrencyCalculatorCard()
                    }

                    // World Telemetry Counters
                    item {
                        Text(
                            text = "WORLD TELEMETRY COUNTERS (LIVE BENCHMARK)",
                            color = NeonAmber,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    item {
                        CyberCard(borderColor = NeonAmber.copy(alpha = 0.5f)) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                CommandCenterRepository.worldTelemetry.forEach { (metric, value) ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(metric, color = CyberTextSecondary, fontSize = 12.5.sp)
                                        Text(
                                            value,
                                            color = NeonCyan,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = FontFamily.Monospace
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Live Foreign Exchange Rates
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "GLOBAL FOREX & CRYPTO TICKER",
                                color = NeonCyan,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                            Text("Real Benchmark", color = CyberTextMuted, fontSize = 10.sp)
                        }
                    }

                    items(CommandCenterRepository.liveCurrencies) { curr ->
                        CurrencyRowCard(curr = curr)
                    }

                    // Real Commodities
                    item {
                        Text(
                            text = "GLOBAL COMMODITIES & PRECIOUS METALS",
                            color = NeonAmber,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    items(CommandCenterRepository.commodities) { comm ->
                        CurrencyRowCard(curr = comm)
                    }

                    // Major Stock Exchanges
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "MAJOR STOCK EXCHANGES",
                                color = NeonEmerald,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                            Text("Live Closing / Pre-Market", color = CyberTextMuted, fontSize = 10.sp)
                        }
                    }

                    items(CommandCenterRepository.stockIndices) { stock ->
                        StockRowCard(stock = stock)
                    }
                }
            }
        }
    }

    // ==================== FULL NEWS ARTICLE READER MODAL ====================
    if (selectedArticleForDetail != null) {
        val article = selectedArticleForDetail!!
        Dialog(
            onDismissRequest = { selectedArticleForDetail = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                shape = RoundedCornerShape(20.dp),
                color = CyberDarkSurface,
                border = BorderStroke(1.dp, NeonCyan)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                ) {
                    // Modal Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            NeonBadge(article.category, color = NeonCyan)
                            NeonBadge(article.country, color = NeonEmerald)
                        }

                        IconButton(onClick = { selectedArticleForDetail = null }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close",
                                tint = NeonCoral
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Article Content Body in Scrollable Column
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = article.title,
                            color = CyberTextPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            lineHeight = 24.sp
                        )

                        Text(
                            text = "Source: ${article.source} • ${article.author} • ${article.publishedDate}",
                            color = NeonAmber,
                            fontSize = 11.5.sp,
                            fontFamily = FontFamily.Monospace
                        )

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            color = CyberCardSurface,
                            border = BorderStroke(1.dp, CyberCardBorder)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "EXECUTIVE SUMMARY",
                                    color = NeonCyan,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = article.summary,
                                    color = CyberTextPrimary,
                                    fontSize = 13.sp,
                                    lineHeight = 19.sp
                                )
                            }
                        }

                        Text(
                            text = "FULL DISPATCH & INTELLIGENCE REPORT",
                            color = NeonEmerald,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )

                        Text(
                            text = if (article.fullContent.isNotBlank()) article.fullContent else article.summary,
                            color = CyberTextSecondary,
                            fontSize = 13.5.sp,
                            lineHeight = 21.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Modal Actions: Read on Platform & Read Aloud
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                val urlToOpen = if (article.url.isNotBlank()) article.url else "https://news.google.com"
                                val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse(urlToOpen))
                                browserIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                context.startActivity(browserIntent)
                            },
                            modifier = Modifier
                                .testTag("open_news_platform_browser_button")
                                .weight(1f)
                                .height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = NeonCyan)
                        ) {
                            Icon(
                                imageVector = Icons.Default.OpenInBrowser,
                                contentDescription = null,
                                tint = CyberBlack,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "READ ON ${article.source.uppercase()}",
                                color = CyberBlack,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }

                        // Voice Speak Button
                        IconButton(
                            onClick = {
                                viewModel.voiceManager.speak(
                                    "${article.title}. Published by ${article.source}. ${article.summary}",
                                    "en"
                                )
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(CyberCardSurface)
                                .border(1.dp, NeonEmerald, RoundedCornerShape(12.dp))
                        ) {
                            Icon(
                                imageVector = Icons.Default.VolumeUp,
                                contentDescription = "Read Aloud",
                                tint = NeonEmerald,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    // ==================== ALL COUNTRIES SEARCH & SELECTOR MODAL ====================
    if (showCountryPickerModal) {
        Dialog(onDismissRequest = { showCountryPickerModal = false }) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 500.dp),
                shape = RoundedCornerShape(20.dp),
                color = CyberDarkSurface,
                border = BorderStroke(1.dp, NeonCyan)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "SELECT GLOBAL COUNTRY",
                            color = NeonCyan,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        IconButton(onClick = { showCountryPickerModal = false }) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = CyberTextMuted)
                        }
                    }

                    OutlinedTextField(
                        value = countrySearchFilter,
                        onValueChange = { countrySearchFilter = it },
                        placeholder = { Text("Search 190+ countries...", color = CyberTextMuted, fontSize = 12.sp) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = NeonCyan) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = CyberCardSurface,
                            unfocusedContainerColor = CyberCardSurface,
                            focusedTextColor = CyberTextPrimary,
                            unfocusedTextColor = CyberTextPrimary,
                            focusedIndicatorColor = NeonCyan,
                            unfocusedIndicatorColor = CyberCardBorder
                        ),
                        singleLine = true
                    )

                    val filteredCountries = CommandCenterRepository.availableCountries.filter {
                        countrySearchFilter.isBlank() || it.first.contains(countrySearchFilter, ignoreCase = true)
                    }

                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(filteredCountries) { (country, flag) ->
                            val isSel = country.equals(selectedCountry, ignoreCase = true)
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        viewModel.selectCountry(country)
                                        showCountryPickerModal = false
                                    },
                                color = if (isSel) NeonCyan.copy(alpha = 0.2f) else CyberCardSurface,
                                border = BorderStroke(1.dp, if (isSel) NeonCyan else CyberCardBorder)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(flag, fontSize = 18.sp)
                                    Text(
                                        text = country,
                                        color = if (isSel) NeonCyan else CyberTextPrimary,
                                        fontSize = 13.sp,
                                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ==================== 3D HOLOGRAPHIC RADAR CANVAS ====================
@Composable
fun Cyber3DHologramTelemetryCard() {
    val infiniteTransition = rememberInfiniteTransition(label = "hologram_rotation")
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "globe_rotation"
    )
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.6f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    CyberCard(
        borderColor = NeonCyan,
        glowColor = NeonCyan.copy(alpha = 0.2f)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "3D WORLD TELEMETRY MATRIX",
                    color = NeonCyan,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
                NeonBadge(text = "LIVE RADAR ACTIVE", color = NeonEmerald)
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 3D Canvas
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val radius = size.height * 0.38f

                    // Draw outer radar grid rings
                    drawCircle(
                        color = NeonCyan.copy(alpha = 0.15f),
                        radius = radius * 1.25f,
                        center = center,
                        style = Stroke(width = 1.dp.toPx())
                    )
                    drawCircle(
                        color = NeonEmerald.copy(alpha = 0.25f),
                        radius = radius,
                        center = center,
                        style = Stroke(width = 1.5.dp.toPx())
                    )
                    drawCircle(
                        color = NeonCyan.copy(alpha = 0.35f),
                        radius = radius * 0.65f,
                        center = center,
                        style = Stroke(width = 1.dp.toPx())
                    )

                    // Draw 3D wireframe latitudes and rotating longitude ellipses
                    rotate(rotation, center) {
                        // Longitude 1
                        drawOval(
                            color = NeonCyan.copy(alpha = 0.6f * pulse),
                            topLeft = Offset(center.x - radius * 0.35f, center.y - radius),
                            size = Size(radius * 0.7f, radius * 2f),
                            style = Stroke(width = 1.5.dp.toPx())
                        )
                        // Longitude 2
                        drawOval(
                            color = NeonEmerald.copy(alpha = 0.6f),
                            topLeft = Offset(center.x - radius * 0.75f, center.y - radius),
                            size = Size(radius * 1.5f, radius * 2f),
                            style = Stroke(width = 1.dp.toPx())
                        )
                        // Horizontal Equator
                        drawOval(
                            color = NeonAmber.copy(alpha = 0.5f),
                            topLeft = Offset(center.x - radius, center.y - radius * 0.3f),
                            size = Size(radius * 2f, radius * 0.6f),
                            style = Stroke(width = 1.5.dp.toPx())
                        )
                    }

                    // Rotating Radar Sweep Line
                    val sweepAngleRad = Math.toRadians(rotation.toDouble() * 1.5)
                    val sweepEnd = Offset(
                        (center.x + radius * 1.25f * cos(sweepAngleRad)).toFloat(),
                        (center.y + radius * 1.25f * sin(sweepAngleRad)).toFloat()
                    )
                    drawLine(
                        brush = Brush.linearGradient(
                            colors = listOf(NeonCyan, NeonEmerald.copy(alpha = 0f)),
                            start = center,
                            end = sweepEnd
                        ),
                        start = center,
                        end = sweepEnd,
                        strokeWidth = 2.5.dp.toPx(),
                        cap = StrokeCap.Round
                    )

                    // Central Core Node
                    drawCircle(
                        color = NeonCyan,
                        radius = 4.dp.toPx() * pulse,
                        center = center
                    )
                }

                // Cyber Matrix Badges in corners
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(4.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("NODES: 194 NATIONS", color = NeonCyan, fontSize = 9.5.sp, fontFamily = FontFamily.Monospace)
                        Text("SYNC: REAL-TIME", color = NeonEmerald, fontSize = 9.5.sp, fontFamily = FontFamily.Monospace)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("QUANTUM SHIELD: 100%", color = NeonPurple, fontSize = 9.5.sp, fontFamily = FontFamily.Monospace)
                        Text("LATENCY: 12ms", color = NeonAmber, fontSize = 9.5.sp, fontFamily = FontFamily.Monospace)
                    }
                }
            }
        }
    }
}

// ==================== INTERACTIVE CURRENCY CALCULATOR ====================
@Composable
fun InteractiveCurrencyCalculatorCard() {
    var amountText by remember { mutableStateOf("1000") }
    var fromCurrency by remember { mutableStateOf("USD") }
    var toCurrency by remember { mutableStateOf("INR") }
    var showFromMenu by remember { mutableStateOf(false) }
    var showToMenu by remember { mutableStateOf(false) }

    val currencies = listOf("USD", "INR", "EUR", "GBP", "AED", "SAR", "JPY", "CAD", "AUD", "CHF", "CNY", "BTC", "ETH")

    val amount = amountText.toDoubleOrNull() ?: 0.0
    val convertedValue = CommandCenterRepository.convertCurrency(amount, fromCurrency, toCurrency)

    CyberCard(
        borderColor = NeonEmerald.copy(alpha = 0.6f),
        glowColor = NeonEmerald.copy(alpha = 0.1f)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.Calculate, contentDescription = null, tint = NeonEmerald, modifier = Modifier.size(18.dp))
                    Text(
                        text = "REAL-TIME CURRENCY CONVERTER",
                        color = NeonEmerald,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }
                Text("Live Interbank Rates", color = CyberTextMuted, fontSize = 10.sp)
            }

            // Input Amount & From Currency
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { if (it.length <= 12) amountText = it },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = CyberDarkSurface,
                        unfocusedContainerColor = CyberDarkSurface,
                        focusedTextColor = CyberTextPrimary,
                        unfocusedTextColor = CyberTextPrimary,
                        focusedIndicatorColor = NeonEmerald,
                        unfocusedIndicatorColor = CyberCardBorder
                    ),
                    singleLine = true,
                    label = { Text("Amount", color = CyberTextMuted, fontSize = 11.sp) }
                )

                // From Currency Selector
                Box {
                    Button(
                        onClick = { showFromMenu = true },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CyberDarkSurface),
                        border = BorderStroke(1.dp, NeonCyan),
                        modifier = Modifier.height(52.dp)
                    ) {
                        Text(fromCurrency, color = NeonCyan, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }

                    DropdownMenu(
                        expanded = showFromMenu,
                        onDismissRequest = { showFromMenu = false },
                        modifier = Modifier.background(CyberDarkSurface)
                    ) {
                        currencies.forEach { c ->
                            DropdownMenuItem(
                                text = { Text(c, color = CyberTextPrimary) },
                                onClick = {
                                    fromCurrency = c
                                    showFromMenu = false
                                }
                            )
                        }
                    }
                }

                // Swap Button
                IconButton(
                    onClick = {
                        val tmp = fromCurrency
                        fromCurrency = toCurrency
                        toCurrency = tmp
                    }
                ) {
                    Icon(Icons.Default.SwapHoriz, contentDescription = "Swap", tint = NeonAmber)
                }

                // To Currency Selector
                Box {
                    Button(
                        onClick = { showToMenu = true },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CyberDarkSurface),
                        border = BorderStroke(1.dp, NeonEmerald),
                        modifier = Modifier.height(52.dp)
                    ) {
                        Text(toCurrency, color = NeonEmerald, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }

                    DropdownMenu(
                        expanded = showToMenu,
                        onDismissRequest = { showToMenu = false },
                        modifier = Modifier.background(CyberDarkSurface)
                    ) {
                        currencies.forEach { c ->
                            DropdownMenuItem(
                                text = { Text(c, color = CyberTextPrimary) },
                                onClick = {
                                    toCurrency = c
                                    showToMenu = false
                                }
                            )
                        }
                    }
                }
            }

            // Calculation Result Banner
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                color = CyberDarkSurface,
                border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "$amountText $fromCurrency =",
                            color = CyberTextSecondary,
                            fontSize = 11.sp
                        )
                        Text(
                            text = if (toCurrency in listOf("BTC", "ETH")) String.format("%.6f %s", convertedValue, toCurrency)
                            else String.format("%,.2f %s", convertedValue, toCurrency),
                            color = NeonEmerald,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    Text(
                        text = "1 $fromCurrency = ${String.format("%.4f", CommandCenterRepository.convertCurrency(1.0, fromCurrency, toCurrency))} $toCurrency",
                        color = NeonAmber,
                        fontSize = 10.5.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }
    }
}

// ==================== GLOBAL WORLD BANK & IMF MACRO CARD ====================
@Composable
fun GlobalWorldBankMacroCard(
    data: WorldMacroTelemetryData,
    onAskAi: () -> Unit
) {
    CyberCard(
        borderColor = NeonCyan,
        glowColor = NeonCyan.copy(alpha = 0.2f)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                    Text("🌍", fontSize = 26.sp)
                    Column {
                        Text(
                            text = "GLOBAL MACRO TELEMETRY (WORLD BANK & IMF)",
                            color = NeonCyan,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = data.primarySource,
                            color = CyberTextMuted,
                            fontSize = 9.5.sp
                        )
                    }
                }

                IconButton(onClick = onAskAi) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = "AI Briefing",
                        tint = NeonCyan,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Text(
                text = data.summary,
                color = CyberTextSecondary,
                fontSize = 12.sp,
                lineHeight = 17.sp
            )

            // 2x2 Core Global Matrix
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = CyberDarkSurface,
                border = BorderStroke(1.dp, CyberCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Global Nominal GDP (IMF):", color = CyberTextMuted, fontSize = 10.5.sp)
                            Text(data.globalGdpNominal, color = NeonEmerald, fontSize = 14.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Annual GDP Growth:", color = CyberTextMuted, fontSize = 10.5.sp)
                            Text(data.globalGdpGrowthRate, color = NeonCyan, fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("World Population (UN):", color = CyberTextMuted, fontSize = 10.5.sp)
                            Text(data.worldPopulation, color = CyberTextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Global Poverty Headcount:", color = CyberTextMuted, fontSize = 10.5.sp)
                            Text(data.globalPovertyHeadcount, color = NeonAmber, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Global Renewable Share:", color = CyberTextMuted, fontSize = 10.5.sp)
                            Text(data.globalRenewableShare, color = NeonEmerald, fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Mean Temp Anomaly:", color = CyberTextMuted, fontSize = 10.5.sp)
                            Text(data.globalMeanTempAnomaly, color = NeonCoral, fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Global Urban AQI / PM2.5:", color = CyberTextMuted, fontSize = 10.5.sp)
                            Text("AQI ${data.globalUrbanAqiAvg} • ${data.globalUrbanPm25} µg/m³", color = NeonCyan, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Global Annual CO2 Emissions:", color = CyberTextMuted, fontSize = 10.5.sp)
                            Text(data.globalCo2EmissionsAnnual, color = CyberTextSecondary, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                        }
                    }
                }
            }
        }
    }
}

// ==================== STATE TELEMETRY DETAIL CARD ====================
@Composable
fun StateTelemetryDetailCard(
    data: RegionalTelemetryData,
    onAskAi: () -> Unit,
    onBackToCountryOverview: () -> Unit = {},
    isSyncing: Boolean = false,
    onSyncLive: (() -> Unit)? = null
) {
    val isStateLevel = !data.stateOrProvince.contains("National", ignoreCase = true) &&
            !data.stateOrProvince.contains("Republic", ignoreCase = true) &&
            !data.stateOrProvince.contains("Overview", ignoreCase = true)

    CyberCard(
        borderColor = NeonEmerald,
        glowColor = NeonEmerald.copy(alpha = 0.15f)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (isStateLevel) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onBackToCountryOverview() },
                    color = NeonEmerald.copy(alpha = 0.15f),
                    border = BorderStroke(1.dp, NeonEmerald)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Back",
                            tint = NeonEmerald,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "VIEW ${data.country.uppercase()} NATIONAL OVERVIEW & MACRO MATRIX",
                            color = NeonEmerald,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
            // Header with Flag and State/Country Title
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(data.flag, fontSize = 28.sp)
                    Column {
                        Text(
                            text = data.stateOrProvince.uppercase(),
                            color = NeonEmerald,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "${data.country} • Hub: ${data.capitalOrMajorCity}",
                            color = CyberTextSecondary,
                            fontSize = 10.5.sp
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (onSyncLive != null) {
                        IconButton(
                            onClick = onSyncLive,
                            enabled = !isSyncing
                        ) {
                            if (isSyncing) {
                                CircularProgressIndicator(
                                    color = NeonEmerald,
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "Sync Live Telemetry",
                                    tint = NeonEmerald,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    IconButton(onClick = onAskAi) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = "AI Briefing",
                            tint = NeonCyan,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Summary description
            Text(
                text = data.regionalSummary,
                color = CyberTextPrimary,
                fontSize = 12.sp,
                lineHeight = 17.sp
            )

            // Section 1: Weather & AQI Pollution Matrix
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = CyberDarkSurface,
                border = BorderStroke(1.dp, CyberCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "🌤️ CLIMATE & AIR QUALITY (AQI)",
                        color = NeonCyan,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("${data.tempC}°C", color = NeonCyan, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                            Text(data.condition, color = CyberTextSecondary, fontSize = 11.sp)
                            Text("Feels like ${data.feelsLikeC}°C • Hum ${data.humidity}%", color = CyberTextMuted, fontSize = 10.sp)
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "AQI ${data.aqi}",
                                    color = if (data.aqi < 50) NeonEmerald else if (data.aqi < 100) NeonAmber else NeonCoral,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                            Text(data.aqiStatus, color = CyberTextSecondary, fontSize = 11.sp)
                            Text("PM2.5: ${data.pm25} µg/m³ • PM10: ${data.pm10}", color = CyberTextMuted, fontSize = 10.sp)
                        }
                    }
                }
            }

            // Section 2: Socio-Economic Matrix & GDP
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = CyberDarkSurface,
                border = BorderStroke(1.dp, CyberCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            text = "📊 SOCIO-ECONOMIC MATRIX & GDP",
                            color = NeonAmber,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(data.worldBankIncomeGroup, color = NeonCyan, fontSize = 9.5.sp, fontFamily = FontFamily.Monospace)
                    }

                    // 2x2 Grid of Key Indicators
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Total GDP:", color = CyberTextMuted, fontSize = 10.5.sp)
                            Text(data.gdpTotal, color = NeonEmerald, fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("GDP Per Capita:", color = CyberTextMuted, fontSize = 10.5.sp)
                            Text(data.gdpPerCapita, color = NeonCyan, fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Poverty Rate:", color = CyberTextMuted, fontSize = 10.5.sp)
                            Text("${data.povertyRatePercent}%", color = if (data.povertyRatePercent < 10) NeonEmerald else NeonCoral, fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Population:", color = CyberTextMuted, fontSize = 10.5.sp)
                            Text(data.population, color = CyberTextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Literacy Rate:", color = CyberTextMuted, fontSize = 10.5.sp)
                            Text("${data.literacyRate}%", color = CyberTextSecondary, fontSize = 12.sp)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("HDI Index:", color = CyberTextMuted, fontSize = 10.5.sp)
                            Text("${data.hdiScore}", color = CyberTextSecondary, fontSize = 12.sp)
                        }
                    }
                }
            }

            // Key Industries & Ecology
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "🏭 PRIMARY INDUSTRIES & ECONOMIC PILLARS",
                    color = CyberTextSecondary,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(data.primaryIndustries) { ind ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = CyberDarkSurface,
                            border = BorderStroke(1.dp, CyberCardBorder)
                        ) {
                            Text(
                                text = ind,
                                color = CyberTextPrimary,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("🌲 Forest Cover: ${data.forestCoverPercent}%", color = CyberTextMuted, fontSize = 10.5.sp)
                    Text("⚡ Clean Energy: ${data.renewableEnergyPercent}%", color = NeonEmerald, fontSize = 10.5.sp)
                }

                Text(
                    text = "Source: ${data.officialDataSource}",
                    color = CyberTextMuted,
                    fontSize = 9.sp,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
    }
}

// ==================== REGIONAL LIST ITEM ====================
@Composable
fun RegionalListItemCard(
    data: RegionalTelemetryData,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        color = if (isSelected) NeonEmerald.copy(alpha = 0.18f) else CyberCardSurface,
        border = BorderStroke(1.dp, if (isSelected) NeonEmerald else CyberCardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(data.flag, fontSize = 20.sp)
                Column {
                    Text(
                        text = data.stateOrProvince,
                        color = if (isSelected) NeonEmerald else CyberTextPrimary,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${data.country} • GDP ${data.gdpTotal} • Per Capita ${data.gdpPerCapita}",
                        color = CyberTextSecondary,
                        fontSize = 10.5.sp
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${data.tempC}°C",
                    color = NeonCyan,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "AQI ${data.aqi}",
                    color = if (data.aqi < 50) NeonEmerald else if (data.aqi < 100) NeonAmber else NeonCoral,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
        }
    }
}

// ==================== NEWS CARD ====================
@Composable
fun NewsCard(
    article: NewsArticle,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(14.dp),
        color = CyberCardSurface,
        border = BorderStroke(1.dp, CyberCardBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                NeonBadge(article.category, color = NeonCyan)
                Text(
                    text = article.timeAgo,
                    color = CyberTextMuted,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = article.title,
                color = CyberTextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 20.sp
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = article.summary,
                color = CyberTextSecondary,
                fontSize = 12.5.sp,
                lineHeight = 18.sp,
                maxLines = 3
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "📰 ${article.source} • ${article.country}",
                    color = NeonAmber,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Full Article",
                        color = NeonCyan,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Icon(
                        imageVector = Icons.Default.ArrowForward,
                        contentDescription = null,
                        tint = NeonCyan,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }
    }
}

// ==================== CURRENCY ROW CARD ====================
@Composable
fun CurrencyRowCard(curr: CurrencyRate) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = CyberCardSurface,
        border = BorderStroke(1.dp, CyberCardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.CurrencyExchange,
                    contentDescription = null,
                    tint = NeonCyan,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = curr.pair,
                    color = CyberTextPrimary,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = if (curr.rate >= 1000) String.format("%,.2f", curr.rate) else String.format("%.4f", curr.rate),
                    color = CyberTextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (curr.isPositive) Icons.Default.TrendingUp else Icons.Default.TrendingDown,
                        contentDescription = null,
                        tint = if (curr.isPositive) NeonEmerald else NeonCoral,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "${if (curr.isPositive) "+" else ""}${curr.change24h}%",
                        color = if (curr.isPositive) NeonEmerald else NeonCoral,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }
    }
}

// ==================== STOCK ROW CARD ====================
@Composable
fun StockRowCard(stock: StockIndex) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = CyberCardSurface,
        border = BorderStroke(1.dp, CyberCardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = stock.symbol,
                    color = NeonCyan,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    text = stock.name,
                    color = CyberTextMuted,
                    fontSize = 11.sp
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = stock.value,
                    color = CyberTextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    text = stock.change,
                    color = if (stock.isUp) NeonEmerald else NeonCoral,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
        }
    }
}

// ==================== GLOBAL SATELLITE & NETWORK TELEMETRY VIEW ====================
data class SatelliteNode(
    val id: String,
    val name: String,
    val constellation: String,
    val altitudeKm: Int,
    val inclinationDeg: Double,
    val velocityKmh: Int,
    val snrDb: Double,
    val uplinkGbps: Double,
    val downlinkGbps: Double,
    val status: String,
    val isLocked: Boolean
)

data class NetworkRouteTraffic(
    val name: String,
    val origin: String,
    val destination: String,
    val currentThroughputTbps: Double,
    val maxCapacityTbps: Double,
    val latencyMs: Int,
    val packetLossPercent: Double,
    val health: String
)

@Composable
fun GlobalSatelliteNetworkTelemetryView(
    viewModel: InshakeViewModel,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    var selectedConstellation by remember { mutableStateOf("ALL") }
    var selectedTimeframe by remember { mutableStateOf("LIVE (1m)") }
    var isLiveStreamActive by remember { mutableStateOf(true) }

    // Live continuous radar sweep animation
    val infiniteTransition = rememberInfiniteTransition(label = "radar_sweep_anim")
    val sweepAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sweep_angle"
    )

    val wavePulse by infiniteTransition.animateFloat(
        initialValue = 0.2f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "wave_pulse"
    )

    val satellites = remember {
        listOf(
            SatelliteNode("SAT-SL-4081", "Starlink v2-Mini #4081", "STARLINK", 550, 53.2, 27360, 28.4, 4.2, 18.6, "OPERATIONAL", true),
            SatelliteNode("SAT-SL-3190", "Starlink v2-Mini #3190", "STARLINK", 548, 53.0, 27355, 26.8, 3.8, 16.2, "OPERATIONAL", true),
            SatelliteNode("SAT-GPS-III", "Navstar GPS III-06", "GPS", 20180, 55.0, 13900, 34.2, 0.8, 2.4, "LOCKED", true),
            SatelliteNode("SAT-GAL-24", "Galileo FOC FM24", "GALILEO", 23222, 56.0, 13100, 33.1, 0.6, 2.1, "LOCKED", true),
            SatelliteNode("SAT-IRD-152", "Iridium NEXT-152", "IRIDIUM", 780, 86.4, 26800, 22.5, 1.2, 3.6, "ROUTING", true),
            SatelliteNode("SAT-DSN-70", "Deep Space Goldstone 70M", "NASA DSN", 35786, 0.0, 11070, 42.0, 12.5, 48.0, "DEEP_LINK", true)
        )
    }

    val networkRoutes = remember {
        listOf(
            NetworkRouteTraffic("Trans-Atlantic Dunant", "Virginia, USA", "Saint-Hilaire, France", 242.6, 300.0, 36, 0.002, "OPTIMAL"),
            NetworkRouteTraffic("Trans-Pacific Unity", "Los Angeles, USA", "Chikura, Japan", 188.4, 240.0, 82, 0.008, "OPTIMAL"),
            NetworkRouteTraffic("Eurasia SEA-ME-WE 6", "Marseille, France", "Singapore", 112.1, 160.0, 128, 0.024, "MODERATE"),
            NetworkRouteTraffic("Southern Cross NEXT", "Sydney, Australia", "Los Angeles, USA", 68.5, 80.0, 134, 0.015, "OPTIMAL")
        )
    }

    val filteredSatellites = remember(selectedConstellation) {
        if (selectedConstellation == "ALL") satellites else satellites.filter { it.constellation == selectedConstellation }
    }

    Column(
        modifier = modifier
            .verticalScroll(scrollState),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Top Global Telemetry Banner
        CyberCard(
            modifier = Modifier.fillMaxWidth(),
            borderColor = NeonCyan
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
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
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(if (isLiveStreamActive) NeonEmerald else NeonCoral)
                        )
                        Text(
                            text = "ORBITAL & GLOBAL TELEMETRY MATRIX",
                            color = NeonCyan,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    NeonBadge(
                        text = if (isLiveStreamActive) "1.42M PKT/S • REAL-TIME" else "STREAM PAUSED",
                        color = if (isLiveStreamActive) NeonEmerald else NeonAmber
                    )
                }

                Text(
                    text = "Global satellite orbital tracking, space-ground laser crosslinks, and intercontinental fiber bandwidth telemetry.",
                    color = CyberTextSecondary,
                    fontSize = 11.5.sp
                )

                // High-level Stats Metric Grid
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MetricMiniBox(
                        title = "GLOBAL THROUGHPUT",
                        value = "1,482.4 Tbps",
                        delta = "+4.2% Peak",
                        color = NeonCyan,
                        modifier = Modifier.weight(1f)
                    )
                    MetricMiniBox(
                        title = "TRACKED SATELLITES",
                        value = "6,412 Active",
                        delta = "100% Locked",
                        color = NeonEmerald,
                        modifier = Modifier.weight(1f)
                    )
                    MetricMiniBox(
                        title = "AVG LATENCY",
                        value = "38.2 ms",
                        delta = "0.012% Loss",
                        color = NeonAmber,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // ==================== SECTION 1: SATELLITE ORBITAL RADAR TRACKER ====================
        CyberCard(
            modifier = Modifier.fillMaxWidth(),
            borderColor = NeonPurple
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "🛰️ ORBITAL SATELLITE RADAR & AZIMUTH",
                        color = NeonPurple,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = "POLAR PROJECTION",
                        color = CyberTextMuted,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }

                // Radar Canvas
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF060B12))
                        .border(1.dp, CyberCardBorder, RoundedCornerShape(12.dp))
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val centerX = size.width / 2f
                        val centerY = size.height / 2f
                        val maxRadius = (minOf(size.width, size.height) / 2f) * 0.88f
                        if (maxRadius <= 1f) return@Canvas

                        // Radar range rings
                        val ringSteps = listOf(0.25f, 0.50f, 0.75f, 1.0f)
                        ringSteps.forEach { step ->
                            drawCircle(
                                color = NeonCyan.copy(alpha = 0.12f),
                                radius = maxRadius * step,
                                center = Offset(centerX, centerY),
                                style = Stroke(width = 1.dp.toPx())
                            )
                        }

                        // Crosshair axis
                        drawLine(
                            color = NeonCyan.copy(alpha = 0.18f),
                            start = Offset(centerX, centerY - maxRadius),
                            end = Offset(centerX, centerY + maxRadius),
                            strokeWidth = 1.dp.toPx()
                        )
                        drawLine(
                            color = NeonCyan.copy(alpha = 0.18f),
                            start = Offset(centerX - maxRadius, centerY),
                            end = Offset(centerX + maxRadius, centerY),
                            strokeWidth = 1.dp.toPx()
                        )

                        // Rotating Radar Beam sweep
                        val rad = Math.toRadians(sweepAngle.toDouble())
                        val endX = centerX + maxRadius * cos(rad).toFloat()
                        val endY = centerY + maxRadius * sin(rad).toFloat()

                        drawLine(
                            brush = Brush.radialGradient(
                                colors = listOf(NeonCyan, Color.Transparent),
                                center = Offset(centerX, centerY),
                                radius = maxRadius
                            ),
                            start = Offset(centerX, centerY),
                            end = Offset(endX, endY),
                            strokeWidth = 2.5.dp.toPx()
                        )

                        // Draw satellite orbital points
                        satellites.forEachIndexed { index, sat ->
                            val angle = (index * 60.0 + sweepAngle * 0.2) % 360.0
                            val angleRad = Math.toRadians(angle)
                            val distanceFactor = when (sat.constellation) {
                                "STARLINK" -> 0.40f
                                "IRIDIUM" -> 0.55f
                                "GPS", "GALILEO" -> 0.78f
                                else -> 0.92f
                            }
                            val satX = centerX + maxRadius * distanceFactor * cos(angleRad).toFloat()
                            val satY = centerY + maxRadius * distanceFactor * sin(angleRad).toFloat()

                            // Glowing blip
                            drawCircle(
                                color = if (sat.constellation == "STARLINK") NeonCyan else NeonAmber,
                                radius = 4.5.dp.toPx() * wavePulse,
                                center = Offset(satX, satY)
                            )
                            drawCircle(
                                color = Color.White,
                                radius = 2.dp.toPx(),
                                center = Offset(satX, satY)
                            )
                        }
                    }

                    // Radar Overlay HUD indicators
                    Column(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                    ) {
                        Text("ELEV: 68.4°", color = NeonCyan, fontSize = 9.5.sp, fontFamily = FontFamily.Monospace)
                        Text("AZ: 142.1° SSE", color = CyberTextSecondary, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                    }

                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        Text("BEAM LOCK: 100%", color = NeonEmerald, fontSize = 9.5.sp, fontFamily = FontFamily.Monospace)
                        Text("DOPPLER: +2.1 kHz", color = CyberTextSecondary, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                    }
                }

                // Constellation Filter Chips
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val filters = listOf("ALL", "STARLINK", "GPS", "GALILEO", "IRIDIUM", "NASA DSN")
                    items(filters) { item ->
                        val isSelected = selectedConstellation == item
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    selectedConstellation = item
                                    viewModel.phoneController.hapticTick()
                                },
                            color = if (isSelected) NeonPurple.copy(alpha = 0.25f) else CyberDarkSurface,
                            border = BorderStroke(1.dp, if (isSelected) NeonPurple else CyberCardBorder)
                        ) {
                            Text(
                                text = item,
                                color = if (isSelected) NeonPurple else CyberTextSecondary,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                // Satellite Nodes Detail List
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    filteredSatellites.forEach { sat ->
                        SatelliteNodeCard(satellite = sat, onPing = {
                            viewModel.phoneController.hapticTick()
                            viewModel.voiceManager.speak("Tracking uplink lock established for ${sat.name}.", "en")
                        })
                    }
                }
            }
        }

        // ==================== SECTION 2: GLOBAL NETWORK TRAFFIC PATTERNS (RECHARTS STYLE) ====================
        CyberCard(
            modifier = Modifier.fillMaxWidth(),
            borderColor = NeonAmber
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "🌐 GLOBAL NETWORK TRAFFIC PATTERNS",
                            color = NeonAmber,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "Intercontinental Backbone Throughput & Latency Flux",
                            color = CyberTextSecondary,
                            fontSize = 10.5.sp
                        )
                    }

                    // Timeframe buttons
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf("1m", "5m", "1h").forEach { tf ->
                            val isSel = selectedTimeframe.contains(tf)
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        selectedTimeframe = tf
                                        viewModel.phoneController.hapticTick()
                                    },
                                color = if (isSel) NeonAmber.copy(alpha = 0.25f) else CyberDarkSurface,
                                border = BorderStroke(1.dp, if (isSel) NeonAmber else CyberCardBorder)
                            ) {
                                Text(
                                    text = tf,
                                    color = if (isSel) NeonAmber else CyberTextMuted,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                // Interactive High-Fidelity Area / Line Graph Canvas
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF070D16))
                        .border(1.dp, CyberCardBorder, RoundedCornerShape(12.dp))
                ) {
                    val trafficPoints = remember {
                        listOf(840f, 920f, 1150f, 1080f, 1260f, 1340f, 1280f, 1420f, 1380f, 1482f)
                    }
                    val ingressPoints = remember {
                        listOf(620f, 710f, 850f, 790f, 940f, 1020f, 980f, 1120f, 1060f, 1180f)
                    }

                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val width = size.width
                        val height = size.height
                        val pad = 24.dp.toPx()
                        val graphW = width - pad * 2
                        val graphH = height - pad * 2

                        // Draw Grid lines
                        for (i in 0..4) {
                            val y = pad + (graphH / 4) * i
                            drawLine(
                                color = Color.White.copy(alpha = 0.05f),
                                start = Offset(pad, y),
                                end = Offset(width - pad, y),
                                strokeWidth = 1.dp.toPx()
                            )
                        }

                        // Path 1: Egress Traffic (Cyan line & gradient area)
                        val stepX = graphW / (trafficPoints.size - 1)
                        val maxVal = 1600f
                        val minVal = 500f

                        val egressPath = Path()
                        val egressAreaPath = Path()

                        trafficPoints.forEachIndexed { index, value ->
                            val x = pad + index * stepX
                            val normalizedY = 1f - ((value - minVal) / (maxVal - minVal))
                            val y = pad + normalizedY * graphH

                            if (index == 0) {
                                egressPath.moveTo(x, y)
                                egressAreaPath.moveTo(x, height - pad)
                                egressAreaPath.lineTo(x, y)
                            } else {
                                egressPath.lineTo(x, y)
                                egressAreaPath.lineTo(x, y)
                            }
                        }
                        egressAreaPath.lineTo(pad + (trafficPoints.size - 1) * stepX, height - pad)
                        egressAreaPath.close()

                        // Draw shaded area
                        drawPath(
                            path = egressAreaPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(NeonCyan.copy(alpha = 0.25f), Color.Transparent),
                                startY = pad,
                                endY = height - pad
                            )
                        )

                        // Draw main spline line
                        drawPath(
                            path = egressPath,
                            color = NeonCyan,
                            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                        )

                        // Path 2: Ingress Traffic (Amber line)
                        val ingressPath = Path()
                        ingressPoints.forEachIndexed { index, value ->
                            val x = pad + index * stepX
                            val normalizedY = 1f - ((value - minVal) / (maxVal - minVal))
                            val y = pad + normalizedY * graphH

                            if (index == 0) {
                                ingressPath.moveTo(x, y)
                            } else {
                                ingressPath.lineTo(x, y)
                            }
                        }
                        drawPath(
                            path = ingressPath,
                            color = NeonAmber,
                            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                        )

                        // Draw live data pulse dots on last point
                        val lastX = pad + (trafficPoints.size - 1) * stepX
                        val lastY = pad + (1f - ((trafficPoints.last() - minVal) / (maxVal - minVal))) * graphH
                        drawCircle(color = NeonCyan, radius = 5.dp.toPx() * wavePulse, center = Offset(lastX, lastY))
                        drawCircle(color = Color.White, radius = 2.5.dp.toPx(), center = Offset(lastX, lastY))
                    }

                    // Top Legend Overlay
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Box(modifier = Modifier.size(8.dp).background(NeonCyan, CircleShape))
                            Text("EGRESS (1,482 Tbps)", color = NeonCyan, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Box(modifier = Modifier.size(8.dp).background(NeonAmber, CircleShape))
                            Text("INGRESS (1,180 Tbps)", color = NeonAmber, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                        }
                    }
                }

                // Intercontinental Fiber Routes
                Text(
                    text = "INTERCONTINENTAL FIBER BACKBONES",
                    color = CyberTextPrimary,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    networkRoutes.forEach { route ->
                        NetworkRouteCard(route = route)
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricMiniBox(
    title: String,
    value: String,
    delta: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = CyberDarkSurface,
        border = BorderStroke(1.dp, color.copy(alpha = 0.3f))
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Text(
                text = title,
                color = CyberTextMuted,
                fontSize = 8.5.sp,
                fontFamily = FontFamily.Monospace
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                color = color,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
            Text(
                text = delta,
                color = CyberTextSecondary,
                fontSize = 9.sp,
                fontFamily = FontFamily.Monospace
            )
        }
    }
}

@Composable
private fun SatelliteNodeCard(
    satellite: SatelliteNode,
    onPing: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = CyberDarkSurface,
        border = BorderStroke(1.dp, CyberCardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = satellite.id,
                        color = NeonCyan,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    NeonBadge(text = satellite.constellation, color = NeonPurple)
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = satellite.name,
                    color = CyberTextPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = "ALT: ${satellite.altitudeKm} km • INC: ${satellite.inclinationDeg}° • SNR: ${satellite.snrDb} dB",
                    color = CyberTextMuted,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "↓ ${satellite.downlinkGbps} Gbps",
                    color = NeonEmerald,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    text = "↑ ${satellite.uplinkGbps} Gbps",
                    color = NeonAmber,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace
                )
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = onPing,
                    modifier = Modifier.height(26.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan.copy(alpha = 0.2f))
                ) {
                    Text("PING", color = NeonCyan, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun NetworkRouteCard(route: NetworkRouteTraffic) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = CyberDarkSurface,
        border = BorderStroke(1.dp, CyberCardBorder)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = route.name,
                    color = CyberTextPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                NeonBadge(
                    text = "${route.latencyMs} ms",
                    color = if (route.latencyMs < 50) NeonEmerald else if (route.latencyMs < 100) NeonCyan else NeonAmber
                )
            }
            Text(
                text = "${route.origin} ➔ ${route.destination}",
                color = CyberTextSecondary,
                fontSize = 10.5.sp
            )
            Spacer(modifier = Modifier.height(6.dp))

            // Progress Bar Capacity Load
            val loadRatio = (route.currentThroughputTbps / route.maxCapacityTbps).toFloat()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${route.currentThroughputTbps} / ${route.maxCapacityTbps} Tbps",
                    color = NeonCyan,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    text = "Loss: ${route.packetLossPercent}%",
                    color = CyberTextMuted,
                    fontSize = 9.5.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color(0xFF1E293B))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(loadRatio)
                        .height(4.dp)
                        .background(
                            if (loadRatio > 0.85f) NeonCoral else if (loadRatio > 0.65f) NeonAmber else NeonEmerald
                        )
                )
            }
        }
    }
}
