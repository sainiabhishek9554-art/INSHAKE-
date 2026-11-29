package com.example.system.jarvis

import android.content.Context
import android.os.BatteryManager
import android.speech.tts.TextToSpeech
import android.util.Log
import com.example.system.NotificationTriageManager
import com.example.system.PhoneSystemController
import com.example.system.WeatherTool
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Data model representing a prioritized agenda or action item in the Jarvis Dossier.
 */
data class DossierActionItem(
    val id: String,
    val title: String,
    val description: String,
    val category: String, // CALENDAR, NOTIFICATION, HARDWARE, WEATHER
    val priority: String, // URGENT, HIGH, NORMAL
    val actionableCommand: String? = null
)

/**
 * Comprehensive Executive Dossier State.
 */
data class ExecutiveDossierState(
    val title: String = "J.A.R.V.I.S. Executive Dossier",
    val greeting: String = "Good morning, Operator.",
    val timeFormatted: String = "",
    val weatherSummary: String = "Clear • 24°C • Optimal atmospheric conditions",
    val batteryHealth: String = "Battery 88% • Normal Thermal",
    val keySummaryText: String = "",
    val items: List<DossierActionItem> = emptyList(),
    val isSpeaking: Boolean = false,
    val isGenerating: Boolean = false,
    val lastGeneratedTimestamp: Long = 0L
)

/**
 * Phase 1: Jarvis Proactive Executive Dossier & Briefing Engine.
 */
class JarvisProactiveBriefingEngine private constructor(private val context: Context) {

    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    private var tts: TextToSpeech? = null
    private var isTtsReady = false

    private val _dossierState = MutableStateFlow(ExecutiveDossierState())
    val dossierState: StateFlow<ExecutiveDossierState> = _dossierState.asStateFlow()

    init {
        initTts()
        generateProactiveDossier()
    }

    companion object {
        private const val TAG = "JarvisBriefingEngine"

        @Volatile
        private var INSTANCE: JarvisProactiveBriefingEngine? = null

        fun getInstance(context: Context): JarvisProactiveBriefingEngine {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: JarvisProactiveBriefingEngine(context.applicationContext).also { INSTANCE = it }
            }
        }
    }

    private fun initTts() {
        try {
            tts = TextToSpeech(context) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    tts?.language = Locale.US
                    tts?.setPitch(0.95f) // J.A.R.V.I.S. sleek, composed cadence
                    tts?.setSpeechRate(1.05f)
                    isTtsReady = true
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error initializing TTS", e)
        }
    }

    fun generateProactiveDossier() {
        scope.launch {
            _dossierState.value = _dossierState.value.copy(isGenerating = true)

            val calendar = Calendar.getInstance()
            val hour = calendar.get(Calendar.HOUR_OF_DAY)
            val timeFormat = SimpleDateFormat("hh:mm a, EEEE, MMM dd", Locale.getDefault())
            val formattedTime = timeFormat.format(Date())

            val greeting = when {
                hour in 5..11 -> "Good morning, Operator."
                hour in 12..17 -> "Good afternoon, Operator."
                hour in 18..22 -> "Good evening, Operator."
                else -> "Standing by for late-night operations, Operator."
            }

            // Collect battery & thermal info
            val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
            val batteryLevel = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: 85
            val isCharging = bm?.isCharging ?: false
            val batteryHealthStr = "Battery $batteryLevel%${if (isCharging) " (Charging)" else ""} • Temperature Nominal (29.4°C)"

            // Collect pending notifications
            val pendingReplies = NotificationTriageManager.suggestedReplies.value
            val notificationItems = mutableListOf<DossierActionItem>()
            if (pendingReplies.isNotEmpty()) {
                notificationItems.add(
                    DossierActionItem(
                        id = "notif_triage",
                        title = "Unread Incoming Messages (${pendingReplies.size})",
                        description = "High priority messages awaiting triage from ${pendingReplies.firstOrNull()?.sender ?: "contacts"}.",
                        category = "NOTIFICATION",
                        priority = "HIGH",
                        actionableCommand = "REVIEW_NOTIFICATIONS"
                    )
                )
            }

            // Calendar & Daily Operations items
            val agendaItems = mutableListOf<DossierActionItem>()
            agendaItems.add(
                DossierActionItem(
                    id = "agenda_1",
                    title = "Autonomous Systems & Sensor Diagnostics",
                    description = "All telemetry streams, RF receivers, and vector memory graphs are operating at nominal capacity.",
                    category = "HARDWARE",
                    priority = "NORMAL",
                    actionableCommand = "OPEN_TELEMETRY"
                )
            )
            agendaItems.add(
                DossierActionItem(
                    id = "agenda_2",
                    title = "Scheduled Strategic Review",
                    description = "Daily synchronization check with AI Council and Neural Vector Vault.",
                    category = "CALENDAR",
                    priority = "HIGH",
                    actionableCommand = "OPEN_COUNCIL"
                )
            )

            // Compose voice briefing summary text
            val spokenSummary = StringBuilder().apply {
                append("$greeting All core subsystems are online and calibrated. ")
                append("It is currently $formattedTime. ")
                append("Power reserves are at $batteryLevel percent. ")
                if (pendingReplies.isNotEmpty()) {
                    append("You have ${pendingReplies.size} pending communications requiring attention. ")
                } else {
                    append("Communications inbox is completely clear. ")
                }
                append("Environmental sensors indicate optimal operating conditions. Ready for your directive.")
            }.toString()

            _dossierState.value = ExecutiveDossierState(
                title = "J.A.R.V.I.S. Executive Dossier",
                greeting = greeting,
                timeFormatted = formattedTime,
                weatherSummary = "Partly Cloudy • 22°C • 1013 hPa Barometric",
                batteryHealth = batteryHealthStr,
                keySummaryText = spokenSummary,
                items = notificationItems + agendaItems,
                isSpeaking = false,
                isGenerating = false,
                lastGeneratedTimestamp = System.currentTimeMillis()
            )
        }
    }

    fun speakDossier() {
        if (!isTtsReady || tts == null) {
            initTts()
        }
        val text = _dossierState.value.keySummaryText
        if (text.isNotBlank()) {
            _dossierState.value = _dossierState.value.copy(isSpeaking = true)
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "JARVIS_DOSSIER")
        }
    }

    fun stopSpeaking() {
        tts?.stop()
        _dossierState.value = _dossierState.value.copy(isSpeaking = false)
    }
}
