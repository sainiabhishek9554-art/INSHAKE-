package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "chat_messages")
data class ChatMessage(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val sender: String, // "USER" or "INSHAKE"
    val text: String,
    val timestamp: Long = System.currentTimeMillis(),
    val actionType: String? = null,
    val languageTag: String? = "en",
    val isSpoken: Boolean = false,
    val searchSourcesJson: String? = null,
    val generatedImageBase64: String? = null,
    val generatedImageCaption: String? = null,
    val mapCardDataJson: String? = null,
    val scheduleCardJson: String? = null,
    val alarmCardJson: String? = null,
    val codeSnippetJson: String? = null,
    val diagnosticCardJson: String? = null,
    val projectCardJson: String? = null,
    val fileCardJson: String? = null,
    val evolutionCardJson: String? = null,
    val ragMetricsJson: String? = null,
    val decisionPlanCardJson: String? = null,
    val suggestionCardJson: String? = null,
    val calendarCardJson: String? = null,
    val weatherCardJson: String? = null,
    val isCacheHit: Boolean = false,
    val latencySavedMs: Long = 0L,
    val explainabilityReason: String? = null,
    val userFeedback: Int = 0 // 0 = none, 1 = thumbs up, -1 = thumbs down
)

@Entity(tableName = "reminder_alarms")
data class ReminderAlarmItem(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val timeDisplay: String, // e.g. "07:00 AM", "05:30 PM", "In 15 mins"
    val triggerTimestamp: Long, // epoch millis
    val isAlarm: Boolean = true, // true = alarm, false = reminder
    val isEnabled: Boolean = true,
    val repeatType: String = "ONCE", // "ONCE", "DAILY", "WEEKDAYS"
    val notes: String = ""
)

@Entity(tableName = "managed_projects")
data class ProjectEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val description: String,
    val status: String = "ACTIVE", // "ACTIVE", "IN_PROGRESS", "COMPLETED", "ON_HOLD"
    val techStack: String = "Kotlin / Python",
    val progressPercent: Int = 50,
    val lastRunStatus: String = "SUCCESS", // "SUCCESS", "RUNNING", "FAILED", "PENDING"
    val lastRunLogs: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "workspace_files")
data class WorkspaceFileEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val fileName: String, // "routine_sync.py", "system_health.sh", "notes.txt"
    val fileType: String, // "PYTHON", "KOTLIN", "BASH", "JSON", "TEXT"
    val content: String,
    val sizeBytes: Long = 0,
    val lastModified: Long = System.currentTimeMillis()
)

@Entity(tableName = "ai_memories")
data class MemoryItem(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val category: String, // "SECURITY_VOICEPRINT", "USER_IDENTITY", "HABIT", "LEARNED_FACT", "SYSTEM_RULE", "USER_PREFERENCE", "CONTACT_ALIAS", "PAST_DECISION"
    val title: String,
    val detail: String,
    val confidence: Float = 0.98f,
    val timestamp: Long = System.currentTimeMillis(),
    val source: String = "USER_INTERACTION", // "USER_INTERACTION", "CONFIRMED_DECISION", "EXPLICIT_SETTING", "SYSTEM_INFERRED"
    val isEncrypted: Boolean = true,
    val tagsJson: String = "[]",
    val embeddingVectorJson: String? = null
)

@Entity(tableName = "personal_schedules")
data class PersonalScheduleItem(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val timeSlot: String, // e.g. "06:30 AM - 07:30 AM", "Morning"
    val dateString: String, // "Tomorrow", "Today", "2026-09-08", "Daily", "Day-Off"
    val category: String = "ROUTINE", // "ROUTINE", "WORKOUT", "DEEP_WORK", "MEETING", "LEISURE", "MEAL", "REST"
    val isCompleted: Boolean = false,
    val isDayOff: Boolean = false,
    val priority: String = "NORMAL", // "HIGH", "NORMAL", "LOW"
    val notes: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "diagnostic_logs")
data class DiagnosticLog(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val component: String, // "AUDIO_MIC", "STORAGE_CACHE", "NETWORK_SYS", "BACKGROUND_TASKS"
    val status: String, // "FIXED", "OPTIMIZED", "HEALTHY", "WARNING"
    val details: String,
    val actionTaken: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "learned_vocabulary")
data class LearnedVocabulary(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val language: String, // "Haryanvi", "Punjabi", "Bhojpuri", "Awadhi", "English", "Japanese", etc.
    val phrase: String,
    val meaning: String,
    val pronunciation: String,
    val exampleSentence: String,
    val masteryLevel: Int = 1 // 1 to 5
)

@Entity(tableName = "traveled_paths")
data class TraveledPathRecord(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val routeSummary: String,
    val startName: String,
    val destinationName: String,
    val startLat: Double,
    val startLon: Double,
    val destLat: Double,
    val destLon: Double,
    val routeType: String,
    val durationMinutes: Double,
    val distanceKm: Double,
    val dayOfWeek: Int, // 1 = Sunday, 2 = Monday, ... 7 = Saturday
    val hourOfDay: Int, // 0 - 23
    val travelCount: Int = 1,
    val userPreferenceScore: Float = 1.0f,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "saved_coder_projects")
data class SavedCoderProjectEntity(
    @PrimaryKey
    val id: String,
    val projectName: String,
    val tagline: String,
    val projectType: String,
    val targetPlatform: String,
    val userIdeaPrompt: String,
    val architectureSummary: String,
    val frontendStack: String,
    val backendStack: String,
    val databaseStack: String,
    val securityAndAuth: String,
    val folderTreeDiagram: String,
    val runAndBuildInstructions: String,
    val filesJson: String,
    val deepThinkingJson: String = "[]",
    val decisionsJson: String = "[]",
    val testResultJson: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val lastModifiedAt: Long = System.currentTimeMillis(),
    val aiEngine: String = "INSHAKE AI Coder Brain"
)

@Entity(tableName = "project_memory")
data class ProjectMemoryEntity(
    @PrimaryKey
    val id: String = "global_project_memory",
    val preferredArchitecture: String = "Clean Architecture (MVVM + Repositories)",
    val preferredNamingConvention: String = "CamelCase for classes/functions, snake_case for DB, PascalCase for types",
    val preferredLibraries: String = "Jetpack Compose, Room, Kotlin Flow, Ktor REST, Material Design 3, Moshi, Coil",
    val codeStyleRules: String = "Strict Type Safety, Guard Clauses, No TODO Placeholders, Self-Documenting Functions",
    val customPromptInstructions: String = "Always generate complete, non-truncated, compilable production code with modular file structure.",
    val lastUpdatedTimestamp: Long = System.currentTimeMillis()
)

data class CodeRefactorSuggestion(
    val id: String = java.util.UUID.randomUUID().toString(),
    val title: String,
    val category: String, // e.g. "⚡ PERFORMANCE", "🛡️ SAFETY", "🧹 CLEAN CODE", "🎨 STYLE"
    val description: String,
    val originalCodeSnippet: String,
    val suggestedCodeSnippet: String,
    val targetLineNumbers: String = "",
    val isApplied: Boolean = false
)

@Entity(tableName = "assistant_config")
data class AssistantConfigEntity(
    @PrimaryKey
    val id: String = "primary_assistant_config",
    val assistantName: String = "INSHAKE AI",
    val personalityStyle: String = "Proactive, Tech-Oriented, Friendly & Precise",
    val systemPromptInstruction: String = "You are INSHAKE, a persistent AI assistant running on the user's Android device (in-app and floating overlay). Speak clearly in Hindi, Hinglish, or English with natural pronunciation. Keep spoken responses short, warm, and low-friction.",
    val preferredLanguage: String = "en",
    val voicePitch: Float = 1.0f,
    val voiceSpeed: Float = 1.0f,
    val isAutoSpeakEnabled: Boolean = true,
    val isHapticFeedbackEnabled: Boolean = true,
    val isFlowModeEnabled: Boolean = false,
    val selectedModel: String = "gemini-3.5-flash",
    val modelTemperature: Float = 0.7f,
    val maxOutputTokens: Int = 2048,
    val themeMode: String = "CYBER_DARK",
    val isMemoryAutoExtractEnabled: Boolean = true,
    val isGoogleSearchGroundingEnabled: Boolean = true,
    val lastUpdatedTimestamp: Long = System.currentTimeMillis()
)


