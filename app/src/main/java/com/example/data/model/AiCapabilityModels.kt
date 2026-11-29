package com.example.data.model

import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

@JsonClass(generateAdapter = true)
data class SearchCitation(
    val title: String,
    val url: String,
    val snippet: String? = null
)

@JsonClass(generateAdapter = true)
data class GoogleMapCardData(
    val type: String = "ROUTE", // "ROUTE" or "PLACE"
    val title: String,
    val subtitle: String = "",
    val address: String? = null,
    val distance: String? = null,
    val duration: String? = null,
    val rating: Float? = null,
    val steps: List<String> = emptyList(),
    val googleMapsUrl: String = "",
    val startLat: Double? = null,
    val startLon: Double? = null,
    val destLat: Double? = null,
    val destLon: Double? = null,
    val category: String? = null
)

data class ImageGenerationResult(
    val base64Data: String,
    val mimeType: String = "image/png",
    val caption: String = "",
    val prompt: String = "",
    val isEdit: Boolean = false,
    val durationMs: Long = 0L
)

@JsonClass(generateAdapter = true)
data class ScheduleTaskItem(
    val id: Long = 0,
    val timeSlot: String,
    val title: String,
    val category: String = "ROUTINE",
    val isCompleted: Boolean = false,
    val isDayOff: Boolean = false
)

@JsonClass(generateAdapter = true)
data class ScheduleCardData(
    val title: String,
    val dateString: String,
    val isDayOff: Boolean = false,
    val tasks: List<ScheduleTaskItem> = emptyList()
)

@JsonClass(generateAdapter = true)
data class AlarmItemData(
    val id: Long = 0,
    val title: String,
    val timeDisplay: String,
    val triggerTimestamp: Long = 0L,
    val isAlarm: Boolean = true,
    val isEnabled: Boolean = true,
    val repeatType: String = "ONCE"
)

@JsonClass(generateAdapter = true)
data class AlarmCardData(
    val title: String = "⏰ Active Alarms & Reminders",
    val alarms: List<AlarmItemData> = emptyList()
)

@JsonClass(generateAdapter = true)
data class CodeSnippetCardData(
    val title: String = "CYBER CODE RUNNER",
    val language: String = "Python",
    val code: String = "",
    val output: String? = null,
    val executionMs: Long = 0L,
    val isSuccess: Boolean = true,
    val isExecuting: Boolean = false
)

@JsonClass(generateAdapter = true)
data class SelfHealingComponentStatus(
    val name: String, // "AUDIO / MIC", "CACHE & STORAGE", "RAM MEMORY", "NETWORK STACK", "DATABASE"
    val status: String, // "OPTIMAL", "RESOLVED", "CLEARED", "HEALTHY"
    val detail: String,
    val isPassed: Boolean = true
)

@JsonClass(generateAdapter = true)
data class SelfHealingReportData(
    val title: String = "🛡️ SYSTEM SELF-HEALING DIAGNOSTIC",
    val healthScorePercent: Int = 100,
    val summary: String = "All systems calibrated & optimal",
    val freedMb: Double = 0.0,
    val components: List<SelfHealingComponentStatus> = emptyList(),
    val timestamp: Long = System.currentTimeMillis()
)

@JsonClass(generateAdapter = true)
data class ProjectItemData(
    val id: Long = 0,
    val name: String,
    val description: String,
    val status: String = "ACTIVE",
    val techStack: String = "Kotlin / Python",
    val progressPercent: Int = 50,
    val lastRunStatus: String = "SUCCESS",
    val lastRunLogs: String = ""
)

@JsonClass(generateAdapter = true)
data class ProjectCardData(
    val title: String = "🚀 Project & Task Workspace",
    val projects: List<ProjectItemData> = emptyList()
)

@JsonClass(generateAdapter = true)
data class TransportOption(
    val mode: String, // "METRO / TRAIN", "FLIGHT", "CAB / EXPRESSWAY", "BUS"
    val name: String, // "Vande Bharat Express / Shatabdi"
    val duration: String, // "1h 45m"
    val costEstimate: String, // "₹450 - ₹1,200"
    val recommendationReason: String, // "Fastest morning transit, avoids peak highway congestion."
    val departureSlot: String? = null
)

@JsonClass(generateAdapter = true)
data class WardrobeAdvice(
    val primaryOutfit: String, // "Comfortable Smart Casuals (Breathable Polo / Stretch Denim)"
    val footwear: String, // "Cushioned Walking Sneakers / Slip-ons"
    val weatherConsideration: String, // "Expected 24°C - 34°C with mild humidity; light layered clothing recommended."
    val accessories: List<String> = emptyList() // ["Sunglasses", "Power Bank", "Cap", "Light Jacket"]
)

@JsonClass(generateAdapter = true)
data class DecisionChecklistItem(
    val id: String,
    val item: String,
    val category: String = "ESSENTIAL", // "ESSENTIAL", "ELECTRONICS", "DOCUMENTS", "HEALTH"
    val isChecked: Boolean = false
)

@JsonClass(generateAdapter = true)
data class DestinationWeatherInfo(
    val location: String,
    val tempDisplay: String, // "28°C"
    val condition: String, // "Clear & Sunny"
    val aqi: String? = "AQI 128 (Moderate)",
    val travelAdvisory: String? = "Favorable travel conditions, clear visibility"
)

@JsonClass(generateAdapter = true)
data class DecisionQuickActionBtn(
    val label: String, // "🗺️ Route in Maps", "🚕 Book Cab", "⏰ Adjust Alarm", "🌤️ Full Forecast"
    val actionType: String, // "OPEN_MAPS", "OPEN_APP", "SET_ALARM", "OPEN_WEATHER"
    val payload: String // "Delhi", "uber", "05:00", "Delhi"
)

@JsonClass(generateAdapter = true)
data class DecisionPlanCardData(
    val title: String = "🧠 AUTONOMOUS EXECUTIVE LIFE COPILOT",
    val triggerContext: String = "Autonomous Life Decision",
    val autoAlarmSet: String? = null,
    val destination: String? = null,
    val departureTime: String? = null,
    val transportRecommendations: List<TransportOption> = emptyList(),
    val wardrobeRecommendation: WardrobeAdvice? = null,
    val packingChecklist: List<DecisionChecklistItem> = emptyList(),
    val weatherForecast: DestinationWeatherInfo? = null,
    val quickActionButtons: List<DecisionQuickActionBtn> = emptyList(),
    val statusSummary: String = "All executive decisions autonomously scheduled & ready",
    val rationale: DecisionEngineRationaleData? = null
)

@JsonClass(generateAdapter = true)
data class TravelOptionItem(
    val category: String, // "TRAIN", "FLIGHT", "CAB", "BUS"
    val title: String, // e.g., "Vande Bharat Express (Train 22436)", "IndiGo 6E-204", "Uber Intercity / Expressway Cab"
    val subtitle: String = "", // e.g., "Fastest Morning Express", "Non-stop Morning Service"
    val departureTime: String, // "06:00 AM"
    val arrivalTime: String, // "08:15 AM"
    val duration: String, // "2h 15m"
    val priceEstimate: String, // "₹850 - ₹1,450"
    val highlights: List<String> = emptyList(), // ["Free Onboard Wi-Fi", "Meal Included", "Punctuality 98%"]
    val bookingAppQuery: String = "irctc", // "irctc", "makemytrip", "uber", "redbus"
    val isRecommended: Boolean = false
)

@JsonClass(generateAdapter = true)
data class TravelWeatherContext(
    val destination: String,
    val tempDisplay: String, // "26°C"
    val feelsLike: String = "28°C",
    val condition: String, // "Partly Cloudy / Clear Sky"
    val conditionIcon: String = "☀️", // "☀️", "⛅", "🌧️", "🌫️"
    val aqiDisplay: String = "AQI 112 (Moderate)",
    val rainProbability: String = "5%",
    val advisoryNote: String = "Pleasant morning weather. Highs around 32°C in the afternoon."
)

@JsonClass(generateAdapter = true)
data class DecisionStepItem(
    val stepNumber: Int,
    val phase: String, // "INTENT_ANALYSIS", "ENTITY_EXTRACTION", "DEVICE_ACTIONS", "TRANSIT_SYNTHESIS", "WEATHER_AQI_AUDIT", "WARDROBE_MATCHING"
    val title: String,
    val description: String,
    val confidenceScore: Float = 0.98f,
    val status: String = "COMPLETED", // "COMPLETED", "EXECUTED", "OPTIMIZED"
    val latencyMs: Long = 12L
)

@JsonClass(generateAdapter = true)
data class DecisionEngineRationaleData(
    val title: String = "🧠 DECISION ENGINE INTERNAL RATIONALE",
    val intentClass: String = "High-Urgency Autonomous Scheduling & Multi-Modal Transit",
    val triggerPhrase: String = "",
    val confidencePercent: Int = 98,
    val totalProcessingTimeMs: Long = 48L,
    val steps: List<DecisionStepItem> = emptyList(),
    val summaryOutcome: String = "Extracted 5:00 AM departure intent, armed 04:00 AM wakeup & 05:00 AM departure alarms via AlarmManager, calculated Vande Bharat & Expressway routes, audited destination weather & AQI.",
    val isCollapsible: Boolean = true
)

@JsonClass(generateAdapter = true)
data class SuggestionCardData(
    val title: String = "🧭 TRAVEL DECISION & SMART ROUTE SUGGESTIONS",
    val origin: String = "Current Location",
    val destination: String = "Delhi",
    val scheduledTime: String = "Tomorrow, 05:00 AM",
    val intentContext: String = "Early Morning Travel / Meeting",
    val alarmsArmed: List<String> = emptyList(), // ["⏰ 04:00 AM (Wakeup Prep)", "⏰ 05:00 AM (Departure)"]
    val travelOptions: List<TravelOptionItem> = emptyList(),
    val weatherContext: TravelWeatherContext? = null,
    val quickActions: List<DecisionQuickActionBtn> = emptyList(),
    val statusMessage: String = "Smart decision flow completed • Device alarms armed",
    val rationale: DecisionEngineRationaleData? = null
)

@JsonClass(generateAdapter = true)
data class WorkspaceFileData(
    val id: Long = 0,
    val fileName: String,
    val fileType: String = "PYTHON",
    val content: String = "",
    val sizeBytes: Long = 0,
    val lastModified: Long = System.currentTimeMillis()
)

@JsonClass(generateAdapter = true)
data class WorkspaceFilesCardData(
    val title: String = "📁 Virtual Cyber Workspace",
    val files: List<WorkspaceFileData> = emptyList()
)

object AiCapabilityParser {
    private val moshi: Moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    private val citationsListType = Types.newParameterizedType(List::class.java, SearchCitation::class.java)
    private val citationsAdapter = moshi.adapter<List<SearchCitation>>(citationsListType)
    private val mapCardAdapter = moshi.adapter(GoogleMapCardData::class.java)
    private val scheduleCardAdapter = moshi.adapter(ScheduleCardData::class.java)
    private val alarmCardAdapter = moshi.adapter(AlarmCardData::class.java)
    private val codeSnippetAdapter = moshi.adapter(CodeSnippetCardData::class.java)
    private val selfHealingAdapter = moshi.adapter(SelfHealingReportData::class.java)
    private val projectCardAdapter = moshi.adapter(ProjectCardData::class.java)
    private val workspaceFilesAdapter = moshi.adapter(WorkspaceFilesCardData::class.java)
    private val evolutionReportAdapter = moshi.adapter(AiEvolutionReportData::class.java)
    private val ragMetricsAdapter = moshi.adapter(RagContextMetrics::class.java)
    private val decisionPlanAdapter = moshi.adapter(DecisionPlanCardData::class.java)
    private val suggestionCardAdapter = moshi.adapter(SuggestionCardData::class.java)
    private val rationaleAdapter = moshi.adapter(DecisionEngineRationaleData::class.java)
    private val calendarCardAdapter = moshi.adapter(CalendarCardData::class.java)
    private val weatherCardAdapter = moshi.adapter(WeatherCardData::class.java)

    fun parseCitations(json: String?): List<SearchCitation> {
        if (json.isNullOrBlank()) return emptyList()
        return try {
            citationsAdapter.fromJson(json) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun serializeCitations(citations: List<SearchCitation>): String {
        return try {
            citationsAdapter.toJson(citations)
        } catch (e: Exception) {
            "[]"
        }
    }

    fun parseMapCard(json: String?): GoogleMapCardData? {
        if (json.isNullOrBlank()) return null
        return try {
            mapCardAdapter.fromJson(json)
        } catch (e: Exception) {
            null
        }
    }

    fun serializeMapCard(data: GoogleMapCardData): String {
        return try {
            mapCardAdapter.toJson(data)
        } catch (e: Exception) {
            "{}"
        }
    }

    fun parseScheduleCard(json: String?): ScheduleCardData? {
        if (json.isNullOrBlank()) return null
        return try {
            scheduleCardAdapter.fromJson(json)
        } catch (e: Exception) {
            null
        }
    }

    fun serializeScheduleCard(data: ScheduleCardData): String {
        return try {
            scheduleCardAdapter.toJson(data)
        } catch (e: Exception) {
            "{}"
        }
    }

    fun parseAlarmCard(json: String?): AlarmCardData? {
        if (json.isNullOrBlank()) return null
        return try {
            alarmCardAdapter.fromJson(json)
        } catch (e: Exception) {
            null
        }
    }

    fun serializeAlarmCard(data: AlarmCardData): String {
        return try {
            alarmCardAdapter.toJson(data)
        } catch (e: Exception) {
            "{}"
        }
    }

    fun parseCodeSnippetCard(json: String?): CodeSnippetCardData? {
        if (json.isNullOrBlank()) return null
        return try {
            codeSnippetAdapter.fromJson(json)
        } catch (e: Exception) {
            null
        }
    }

    fun serializeCodeSnippetCard(data: CodeSnippetCardData): String {
        return try {
            codeSnippetAdapter.toJson(data)
        } catch (e: Exception) {
            "{}"
        }
    }

    fun parseSelfHealingReport(json: String?): SelfHealingReportData? {
        if (json.isNullOrBlank()) return null
        return try {
            selfHealingAdapter.fromJson(json)
        } catch (e: Exception) {
            null
        }
    }

    fun serializeSelfHealingReport(data: SelfHealingReportData): String {
        return try {
            selfHealingAdapter.toJson(data)
        } catch (e: Exception) {
            "{}"
        }
    }

    fun parseProjectCard(json: String?): ProjectCardData? {
        if (json.isNullOrBlank()) return null
        return try {
            projectCardAdapter.fromJson(json)
        } catch (e: Exception) {
            null
        }
    }

    fun serializeProjectCard(data: ProjectCardData): String {
        return try {
            projectCardAdapter.toJson(data)
        } catch (e: Exception) {
            "{}"
        }
    }

    fun parseWorkspaceFilesCard(json: String?): WorkspaceFilesCardData? {
        if (json.isNullOrBlank()) return null
        return try {
            workspaceFilesAdapter.fromJson(json)
        } catch (e: Exception) {
            null
        }
    }

    fun serializeWorkspaceFilesCard(data: WorkspaceFilesCardData): String {
        return try {
            workspaceFilesAdapter.toJson(data)
        } catch (e: Exception) {
            "{}"
        }
    }

    fun parseEvolutionReport(json: String?): AiEvolutionReportData? {
        if (json.isNullOrBlank()) return null
        return try {
            evolutionReportAdapter.fromJson(json)
        } catch (e: Exception) {
            null
        }
    }

    fun serializeEvolutionReport(data: AiEvolutionReportData): String {
        return try {
            evolutionReportAdapter.toJson(data)
        } catch (e: Exception) {
            "{}"
        }
    }

    fun parseRagMetrics(json: String?): RagContextMetrics? {
        if (json.isNullOrBlank()) return null
        return try {
            ragMetricsAdapter.fromJson(json)
        } catch (e: Exception) {
            null
        }
    }

    fun serializeRagMetrics(data: RagContextMetrics): String {
        return try {
            ragMetricsAdapter.toJson(data)
        } catch (e: Exception) {
            "{}"
        }
    }

    fun parseDecisionPlanCard(json: String?): DecisionPlanCardData? {
        if (json.isNullOrBlank()) return null
        return try {
            decisionPlanAdapter.fromJson(json)
        } catch (e: Exception) {
            null
        }
    }

    fun serializeDecisionPlanCard(data: DecisionPlanCardData): String {
        return try {
            decisionPlanAdapter.toJson(data)
        } catch (e: Exception) {
            "{}"
        }
    }

    fun parseSuggestionCard(json: String?): SuggestionCardData? {
        if (json.isNullOrBlank()) return null
        return try {
            suggestionCardAdapter.fromJson(json)
        } catch (e: Exception) {
            null
        }
    }

    fun serializeSuggestionCard(data: SuggestionCardData): String {
        return try {
            suggestionCardAdapter.toJson(data)
        } catch (e: Exception) {
            "{}"
        }
    }

    fun parseDecisionRationale(json: String?): DecisionEngineRationaleData? {
        if (json.isNullOrBlank()) return null
        return try {
            rationaleAdapter.fromJson(json)
        } catch (e: Exception) {
            null
        }
    }

    fun serializeDecisionRationale(data: DecisionEngineRationaleData): String {
        return try {
            rationaleAdapter.toJson(data)
        } catch (e: Exception) {
            "{}"
        }
    }

    fun parseCalendarCard(json: String?): CalendarCardData? {
        if (json.isNullOrBlank()) return null
        return try {
            calendarCardAdapter.fromJson(json)
        } catch (e: Exception) {
            null
        }
    }

    fun serializeCalendarCard(data: CalendarCardData): String {
        return try {
            calendarCardAdapter.toJson(data)
        } catch (e: Exception) {
            "{}"
        }
    }

    fun parseWeatherCard(json: String?): WeatherCardData? {
        if (json.isNullOrBlank()) return null
        return try {
            weatherCardAdapter.fromJson(json)
        } catch (e: Exception) {
            null
        }
    }

    fun serializeWeatherCard(data: WeatherCardData): String {
        return try {
            weatherCardAdapter.toJson(data)
        } catch (e: Exception) {
            "{}"
        }
    }
}
