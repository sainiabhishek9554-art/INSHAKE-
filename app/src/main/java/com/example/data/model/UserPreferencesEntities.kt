package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_preferences")
data class UserPreferencesEntity(
    @PrimaryKey
    val id: String = "primary_user_preferences",
    val userName: String = "Cyber Pilot",
    val themeMode: String = "CYBER_DARK", // CYBER_DARK, NEON_MATRIX, HOLOGRAPHIC_BLUE, SOLAR_LIGHT
    val enableVoiceFeedback: Boolean = true,
    val enableHapticFeedback: Boolean = true,
    val enableSoundEffects: Boolean = true,
    val preferredLanguage: String = "en",
    val micSensitivityLevel: String = "NORMAL", // LOW, NORMAL, HIGH, MAXIMUM
    val hudDisplayMode: String = "HOLOGRAPHIC", // HOLOGRAPHIC, MINIMAL, FULL_TELEMETRY
    val enableAutoMapSync: Boolean = true,
    val enableOfflineMode: Boolean = false,
    val securityLockEnabled: Boolean = false,
    val customPromptInstructions: String = "You are INSHAKE, an advanced local assistant.",
    val autoClearHistoryDays: Int = 30,
    val defaultNavigationProvider: String = "OPENSTREETMAP", // OPENSTREETMAP, MAPBOX, GOOGLE_MAPS
    val lastUpdatedTimestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "command_history")
data class CommandHistoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val commandText: String,
    val commandType: String = "VOICE", // "VOICE", "TEXT", "QUICK_ACTION", "AUTOMATION", "GESTURE"
    val executionStatus: String = "SUCCESS", // "SUCCESS", "FAILED", "PARTIAL", "CANCELLED"
    val intentCategory: String = "ASSISTANT", // "NAVIGATION", "SYSTEM", "ASSISTANT", "CODER", "DIAGNOSTIC", "ALARM"
    val resultSummary: String = "",
    val sessionId: String? = null,
    val latencyMs: Long = 0L,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "session_data")
data class SessionDataEntity(
    @PrimaryKey
    val sessionId: String,
    val sessionTitle: String = "Assistant Active Session",
    val startTime: Long = System.currentTimeMillis(),
    val lastActiveTime: Long = System.currentTimeMillis(),
    val interactionCount: Int = 1,
    val activeFeatureMode: String = "ASSISTANT_HUD", // "ASSISTANT_HUD", "NAVIGATION", "CODER_STUDIO", "CYBER_DEFENSE"
    val sessionSummary: String = "",
    val isArchived: Boolean = false,
    val metadataJson: String = "{}"
)
