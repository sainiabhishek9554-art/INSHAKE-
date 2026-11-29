package com.example.data.repository

import com.example.data.local.UserPreferencesDao
import com.example.data.local.CommandHistoryDao
import com.example.data.local.SessionDataDao
import com.example.data.model.UserPreferencesEntity
import com.example.data.model.CommandHistoryEntity
import com.example.data.model.SessionDataEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class InshakeDataRepository(
    private val userPreferencesDao: UserPreferencesDao,
    private val commandHistoryDao: CommandHistoryDao,
    private val sessionDataDao: SessionDataDao
) {
    val userPreferencesFlow: Flow<UserPreferencesEntity> =
        userPreferencesDao.getUserPreferencesFlow().map { it ?: UserPreferencesEntity() }

    val recentCommandsFlow: Flow<List<CommandHistoryEntity>> =
        commandHistoryDao.getRecentCommands(100)

    val activeSessionsFlow: Flow<List<SessionDataEntity>> =
        sessionDataDao.getActiveSessions()

    suspend fun getUserPreferences(): UserPreferencesEntity {
        return userPreferencesDao.getUserPreferences() ?: UserPreferencesEntity().also {
            userPreferencesDao.saveUserPreferences(it)
        }
    }

    suspend fun saveUserPreferences(preferences: UserPreferencesEntity) {
        userPreferencesDao.saveUserPreferences(preferences)
    }

    suspend fun logCommand(
        commandText: String,
        commandType: String = "VOICE",
        executionStatus: String = "SUCCESS",
        intentCategory: String = "ASSISTANT",
        resultSummary: String = "",
        sessionId: String? = null,
        latencyMs: Long = 0L
    ): Long {
        val entity = CommandHistoryEntity(
            commandText = commandText,
            commandType = commandType,
            executionStatus = executionStatus,
            intentCategory = intentCategory,
            resultSummary = resultSummary,
            sessionId = sessionId,
            latencyMs = latencyMs,
            timestamp = System.currentTimeMillis()
        )
        return commandHistoryDao.insertCommand(entity)
    }

    fun searchCommands(query: String): Flow<List<CommandHistoryEntity>> {
        return commandHistoryDao.searchCommandHistory(query)
    }

    suspend fun clearCommandHistory() {
        commandHistoryDao.clearAllHistory()
    }

    suspend fun getOrCreateCurrentSession(
        sessionTitle: String = "Assistant Active Session",
        activeFeatureMode: String = "ASSISTANT_HUD"
    ): SessionDataEntity {
        val existing = sessionDataDao.getLatestActiveSession()
        return if (existing != null) {
            sessionDataDao.touchSession(existing.sessionId)
            existing
        } else {
            val newSession = SessionDataEntity(
                sessionId = "session_${System.currentTimeMillis()}",
                sessionTitle = sessionTitle,
                activeFeatureMode = activeFeatureMode
            )
            sessionDataDao.saveSession(newSession)
            newSession
        }
    }

    suspend fun recordSessionInteraction(sessionId: String) {
        sessionDataDao.touchSession(sessionId)
    }

    suspend fun archiveSession(sessionId: String) {
        sessionDataDao.archiveSession(sessionId)
    }

    suspend fun clearAllSessions() {
        sessionDataDao.clearAllSessions()
    }
}
