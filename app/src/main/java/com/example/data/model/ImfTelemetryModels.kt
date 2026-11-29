package com.example.data.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCoral
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonPurple

/**
 * Historical and forecasted IMF World Economic Outlook data point for time-series charts.
 */
data class ImfTimeSeriesPoint(
    val period: String, // e.g., "2020", "2021", "2022", "2023", "2024", "2025", "2026 (Live)", "2027 (Proj)"
    val year: Int,
    val realGdpGrowthPct: Float,    // e.g. 3.2%
    val globalGdpTrillionUsd: Float,// e.g. 115.4
    val inflationRatePct: Float,    // e.g. 4.2%
    val debtToGdpPct: Float,        // e.g. 93.2%
    val tradeVolumeGrowthPct: Float,// e.g. 3.4%
    val renewableSharePct: Float,   // e.g. 30.2%
    val sdrBasketRateUsd: Float     // e.g. 1.34 USD per SDR
)

/**
 * Country / Economic Bloc macro telemetry comparison point.
 */
data class ImfCountryComparisonPoint(
    val countryCode: String,
    val countryName: String,
    val flag: String,
    val gdpNominalTrillion: Float,
    val realGrowthRatePct: Float,
    val inflationPct: Float,
    val debtToGdpPct: Float,
    val fxReservesBillionUsd: Float,
    val currentAccountPctGdp: Float,
    val color: Color
)

/**
 * Multi-dimensional Macro Resilience Axis for Radar/Spider charts.
 */
data class ImfMacroResilienceAxis(
    val axisName: String,
    val globalScore: Float,      // 0 - 100
    val advancedEconomies: Float,
    val emergingEconomies: Float
)

/**
 * Metric configuration for Recharts-style visualizer.
 */
enum class ImfTelemetryMetric(
    val displayName: String,
    val unit: String,
    val prefix: String = "",
    val suffix: String = "",
    val primaryColor: Color,
    val description: String
) {
    REAL_GDP_GROWTH(
        displayName = "Real GDP Growth",
        unit = "%",
        suffix = "%",
        primaryColor = NeonCyan,
        description = "Annual percentage change in global constant-price output (IMF WEO benchmark)"
    ),
    GLOBAL_GDP_NOMINAL(
        displayName = "Global Nominal Output",
        unit = "Trillion USD",
        prefix = "$",
        suffix = "T",
        primaryColor = NeonEmerald,
        description = "Total worldwide gross domestic product in nominal USD at market exchange rates"
    ),
    INFLATION_RATE(
        displayName = "Headline Inflation",
        unit = "%",
        suffix = "%",
        primaryColor = NeonCoral,
        description = "Global consumer price index annual inflation average across developed & emerging markets"
    ),
    DEBT_TO_GDP(
        displayName = "Global Sovereign Debt",
        unit = "% of GDP",
        suffix = "%",
        primaryColor = NeonAmber,
        description = "General government gross sovereign debt relative to aggregate worldwide GDP"
    ),
    RENEWABLE_SHARE(
        displayName = "Clean Energy Share",
        unit = "% of Grid",
        suffix = "%",
        primaryColor = NeonPurple,
        description = "Share of electricity produced from solar, wind, and low-carbon renewable generation"
    )
}

/**
 * Chart display style matching Recharts components.
 */
enum class ImfChartType(val label: String, val icon: String) {
    AREA_SPLINE("Area Spline", "📈"),
    BAR_COMPARISON("Bar Chart", "📊"),
    MACRO_RADAR("Macro Radar", "🕸️"),
    RADIAL_GAUGES("Radial Rings", "🎯")
}

/**
 * Time range filter for charts.
 */
enum class ImfTimeHorizon(val label: String, val pointCount: Int) {
    HORIZON_3Y("3Y", 3),
    HORIZON_5Y("5Y", 5),
    HORIZON_ALL("All (2020-2027)", 8)
}

/**
 * Master repository data generator for IMF Real-Time Global Telemetry.
 */
object ImfTelemetryRepository {

    val timeSeriesData: List<ImfTimeSeriesPoint> = listOf(
        ImfTimeSeriesPoint(
            period = "2020",
            year = 2020,
            realGdpGrowthPct = -2.8f,
            globalGdpTrillionUsd = 85.2f,
            inflationRatePct = 3.2f,
            debtToGdpPct = 99.8f,
            tradeVolumeGrowthPct = -8.1f,
            renewableSharePct = 22.4f,
            sdrBasketRateUsd = 1.44f
        ),
        ImfTimeSeriesPoint(
            period = "2021",
            year = 2021,
            realGdpGrowthPct = 6.3f,
            globalGdpTrillionUsd = 96.5f,
            inflationRatePct = 4.7f,
            debtToGdpPct = 95.6f,
            tradeVolumeGrowthPct = 10.4f,
            renewableSharePct = 24.1f,
            sdrBasketRateUsd = 1.42f
        ),
        ImfTimeSeriesPoint(
            period = "2022",
            year = 2022,
            realGdpGrowthPct = 3.5f,
            globalGdpTrillionUsd = 100.8f,
            inflationRatePct = 8.7f,
            debtToGdpPct = 92.1f,
            tradeVolumeGrowthPct = 5.3f,
            renewableSharePct = 26.3f,
            sdrBasketRateUsd = 1.33f
        ),
        ImfTimeSeriesPoint(
            period = "2023",
            year = 2023,
            realGdpGrowthPct = 3.3f,
            globalGdpTrillionUsd = 105.4f,
            inflationRatePct = 6.8f,
            debtToGdpPct = 93.4f,
            tradeVolumeGrowthPct = 0.8f,
            renewableSharePct = 28.0f,
            sdrBasketRateUsd = 1.32f
        ),
        ImfTimeSeriesPoint(
            period = "2024",
            year = 2024,
            realGdpGrowthPct = 3.2f,
            globalGdpTrillionUsd = 110.1f,
            inflationRatePct = 5.7f,
            debtToGdpPct = 93.0f,
            tradeVolumeGrowthPct = 3.1f,
            renewableSharePct = 29.1f,
            sdrBasketRateUsd = 1.33f
        ),
        ImfTimeSeriesPoint(
            period = "2025 (Live)",
            year = 2025,
            realGdpGrowthPct = 3.2f,
            globalGdpTrillionUsd = 115.4f,
            inflationRatePct = 4.2f,
            debtToGdpPct = 93.2f,
            tradeVolumeGrowthPct = 3.4f,
            renewableSharePct = 30.2f,
            sdrBasketRateUsd = 1.34f
        ),
        ImfTimeSeriesPoint(
            period = "2026 (Live)",
            year = 2026,
            realGdpGrowthPct = 3.3f,
            globalGdpTrillionUsd = 120.8f,
            inflationRatePct = 3.6f,
            debtToGdpPct = 93.8f,
            tradeVolumeGrowthPct = 3.6f,
            renewableSharePct = 32.4f,
            sdrBasketRateUsd = 1.35f
        ),
        ImfTimeSeriesPoint(
            period = "2027 (Proj)",
            year = 2027,
            realGdpGrowthPct = 3.4f,
            globalGdpTrillionUsd = 126.5f,
            inflationRatePct = 3.2f,
            debtToGdpPct = 94.1f,
            tradeVolumeGrowthPct = 3.8f,
            renewableSharePct = 34.8f,
            sdrBasketRateUsd = 1.36f
        )
    )

    val countryComparisons: List<ImfCountryComparisonPoint> = listOf(
        ImfCountryComparisonPoint("USA", "United States", "🇺🇸", 29.2f, 2.8f, 2.9f, 122.3f, 245f, -3.1f, NeonCyan),
        ImfCountryComparisonPoint("CHN", "China", "🇨🇳", 19.4f, 4.8f, 0.6f, 83.6f, 3250f, 1.8f, NeonCoral),
        ImfCountryComparisonPoint("IND", "India", "🇮🇳", 4.3f, 7.0f, 4.5f, 81.2f, 680f, -1.2f, NeonEmerald),
        ImfCountryComparisonPoint("DEU", "Germany", "🇩🇪", 4.7f, 0.8f, 2.4f, 63.8f, 310f, 6.2f, NeonAmber),
        ImfCountryComparisonPoint("JPN", "Japan", "🇯🇵", 4.2f, 1.1f, 2.2f, 255.4f, 1240f, 3.5f, NeonPurple),
        ImfCountryComparisonPoint("GBR", "United Kingdom", "🇬🇧", 3.6f, 1.3f, 2.6f, 99.4f, 185f, -3.4f, Color(0xFF38BDF8)),
        ImfCountryComparisonPoint("BRA", "Brazil", "🇧🇷", 2.3f, 2.5f, 4.1f, 86.7f, 360f, -1.9f, Color(0xFFA3E635)),
        ImfCountryComparisonPoint("GLB", "World Avg", "🌍", 115.4f, 3.2f, 4.2f, 93.2f, 15200f, 0.0f, Color(0xFFF472B6))
    )

    val resilienceRadarAxes: List<ImfMacroResilienceAxis> = listOf(
        ImfMacroResilienceAxis("Growth Momentum", 72f, 65f, 82f),
        ImfMacroResilienceAxis("Price Stability", 68f, 80f, 58f),
        ImfMacroResilienceAxis("Fiscal Space", 54f, 48f, 62f),
        ImfMacroResilienceAxis("External Balances", 76f, 74f, 78f),
        ImfMacroResilienceAxis("Clean Energy Transition", 64f, 78f, 52f),
        ImfMacroResilienceAxis("Digital Infrastructure", 80f, 88f, 72f)
    )
}
