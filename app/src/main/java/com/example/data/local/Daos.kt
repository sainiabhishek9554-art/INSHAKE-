package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.UserPreferencesEntity
import com.example.data.model.CommandHistoryEntity
import com.example.data.model.SessionDataEntity
import com.example.data.model.AssistantConfigEntity
import com.example.data.model.PromptCacheEntity
import com.example.data.model.SystemConfigCacheEntity
import com.example.data.model.ChatMessage
import com.example.data.model.DiagnosticLog
import com.example.data.model.LearnedVocabulary
import com.example.data.model.MemoryItem
import com.example.data.model.PersonalScheduleItem
import com.example.data.model.TraveledPathRecord
import kotlinx.coroutines.flow.Flow

@Dao
interface ChatMessageDao {
    @Query("SELECT * FROM chat_messages ORDER BY timestamp ASC")
    fun getAllMessages(): Flow<List<ChatMessage>>

    @Query("SELECT * FROM chat_messages ORDER BY timestamp DESC LIMIT :limit")
    fun getRecentMessages(limit: Int = 100): Flow<List<ChatMessage>>

    @Query("SELECT * FROM chat_messages WHERE id = :id LIMIT 1")
    suspend fun getMessageById(id: Long): ChatMessage?

    @Query("SELECT * FROM chat_messages WHERE text LIKE '%' || :query || '%' ORDER BY timestamp DESC")
    fun searchMessages(query: String): Flow<List<ChatMessage>>

    @Query("SELECT COUNT(*) FROM chat_messages")
    suspend fun getMessageCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: ChatMessage): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessages(messages: List<ChatMessage>): List<Long>

    @Update
    suspend fun updateMessage(message: ChatMessage)

    @Query("UPDATE chat_messages SET userFeedback = :feedback WHERE id = :id")
    suspend fun updateFeedback(id: Long, feedback: Int)

    @Delete
    suspend fun deleteMessage(message: ChatMessage)

    @Query("DELETE FROM chat_messages WHERE id = :id")
    suspend fun deleteMessageById(id: Long)

    @Query("DELETE FROM chat_messages")
    suspend fun clearAll()
}

@Dao
interface MemoryDao {
    @Query("SELECT * FROM ai_memories ORDER BY timestamp DESC")
    fun getAllMemories(): Flow<List<MemoryItem>>

    @Query("SELECT * FROM ai_memories WHERE category = :category ORDER BY timestamp DESC")
    fun getMemoriesByCategory(category: String): Flow<List<MemoryItem>>

    @Query("SELECT * FROM ai_memories WHERE title LIKE '%' || :query || '%' OR detail LIKE '%' || :query || '%' ORDER BY timestamp DESC")
    fun searchMemories(query: String): Flow<List<MemoryItem>>

    @Query("SELECT * FROM ai_memories WHERE id = :id LIMIT 1")
    suspend fun getMemoryById(id: Long): MemoryItem?

    @Query("SELECT COUNT(*) FROM ai_memories")
    suspend fun getMemoryCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMemory(memory: MemoryItem): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMemories(memories: List<MemoryItem>): List<Long>

    @Update
    suspend fun updateMemory(memory: MemoryItem)

    @Query("DELETE FROM ai_memories WHERE id = :id")
    suspend fun deleteMemory(id: Long)

    @Query("DELETE FROM ai_memories")
    suspend fun clearMemories()
}

@Dao
interface VocabularyDao {
    @Query("SELECT * FROM learned_vocabulary WHERE language = :language ORDER BY id DESC")
    fun getVocabularyForLanguage(language: String): Flow<List<LearnedVocabulary>>

    @Query("SELECT * FROM learned_vocabulary ORDER BY id DESC")
    fun getAllVocabulary(): Flow<List<LearnedVocabulary>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVocabulary(vocab: LearnedVocabulary): Long
}

@Dao
interface TraveledPathDao {
    @Query("SELECT * FROM traveled_paths ORDER BY travelCount DESC, timestamp DESC")
    fun getAllTraveledPaths(): Flow<List<TraveledPathRecord>>

    @Query("SELECT * FROM traveled_paths ORDER BY travelCount DESC, timestamp DESC")
    suspend fun getTraveledPathsList(): List<TraveledPathRecord>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdatePath(path: TraveledPathRecord): Long

    @Query("UPDATE traveled_paths SET travelCount = travelCount + 1, timestamp = :now WHERE id = :id")
    suspend fun incrementPathCount(id: Long, now: Long = System.currentTimeMillis())

    @Query("DELETE FROM traveled_paths")
    suspend fun clearAllPaths()
}

@Dao
interface PersonalScheduleDao {
    @Query("SELECT * FROM personal_schedules ORDER BY id ASC")
    fun getAllSchedules(): Flow<List<PersonalScheduleItem>>

    @Query("SELECT * FROM personal_schedules WHERE dateString = :dateString ORDER BY id ASC")
    fun getSchedulesForDate(dateString: String): Flow<List<PersonalScheduleItem>>

    @Query("SELECT * FROM personal_schedules WHERE dateString = :dateString ORDER BY id ASC")
    suspend fun getSchedulesListForDate(dateString: String): List<PersonalScheduleItem>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSchedule(item: PersonalScheduleItem): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSchedules(items: List<PersonalScheduleItem>): List<Long>

    @Query("UPDATE personal_schedules SET isCompleted = :isCompleted WHERE id = :id")
    suspend fun updateCompletion(id: Long, isCompleted: Boolean)

    @Query("UPDATE personal_schedules SET isDayOff = :isDayOff WHERE dateString = :dateString")
    suspend fun markDayOff(dateString: String, isDayOff: Boolean)

    @Query("DELETE FROM personal_schedules WHERE id = :id")
    suspend fun deleteSchedule(id: Long)

    @Query("DELETE FROM personal_schedules WHERE dateString = :dateString")
    suspend fun clearSchedulesForDate(dateString: String)

    @Query("DELETE FROM personal_schedules")
    suspend fun clearAll()
}

@Dao
interface DiagnosticLogDao {
    @Query("SELECT * FROM diagnostic_logs ORDER BY timestamp DESC LIMIT 50")
    fun getRecentLogs(): Flow<List<DiagnosticLog>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: DiagnosticLog): Long

    @Query("DELETE FROM diagnostic_logs")
    suspend fun clearAll()
}

@Dao
interface ReminderAlarmDao {
    @Query("SELECT * FROM reminder_alarms ORDER BY triggerTimestamp ASC")
    fun getAllAlarms(): Flow<List<com.example.data.model.ReminderAlarmItem>>

    @Query("SELECT * FROM reminder_alarms ORDER BY triggerTimestamp ASC")
    suspend fun getAllAlarmsList(): List<com.example.data.model.ReminderAlarmItem>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAlarm(alarm: com.example.data.model.ReminderAlarmItem): Long

    @Query("UPDATE reminder_alarms SET isEnabled = :isEnabled WHERE id = :id")
    suspend fun toggleAlarmEnabled(id: Long, isEnabled: Boolean)

    @Query("DELETE FROM reminder_alarms WHERE id = :id")
    suspend fun deleteAlarm(id: Long)

    @Query("DELETE FROM reminder_alarms")
    suspend fun clearAll()
}

@Dao
interface ProjectDao {
    @Query("SELECT * FROM managed_projects ORDER BY createdAt DESC")
    fun getAllProjects(): Flow<List<com.example.data.model.ProjectEntity>>

    @Query("SELECT * FROM managed_projects ORDER BY createdAt DESC")
    suspend fun getAllProjectsList(): List<com.example.data.model.ProjectEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProject(project: com.example.data.model.ProjectEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProjects(projects: List<com.example.data.model.ProjectEntity>): List<Long>

    @Query("UPDATE managed_projects SET status = :status, progressPercent = :progress, lastRunStatus = :runStatus, lastRunLogs = :logs WHERE id = :id")
    suspend fun updateProjectStatus(id: Long, status: String, progress: Int, runStatus: String, logs: String)

    @Query("DELETE FROM managed_projects WHERE id = :id")
    suspend fun deleteProject(id: Long)

    @Query("DELETE FROM managed_projects")
    suspend fun clearAll()
}

@Dao
interface WorkspaceFileDao {
    @Query("SELECT * FROM workspace_files ORDER BY lastModified DESC")
    fun getAllFiles(): Flow<List<com.example.data.model.WorkspaceFileEntity>>

    @Query("SELECT * FROM workspace_files ORDER BY lastModified DESC")
    suspend fun getAllFilesList(): List<com.example.data.model.WorkspaceFileEntity>

    @Query("SELECT * FROM workspace_files WHERE fileName = :name LIMIT 1")
    suspend fun getFileByName(name: String): com.example.data.model.WorkspaceFileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFile(file: com.example.data.model.WorkspaceFileEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFiles(files: List<com.example.data.model.WorkspaceFileEntity>): List<Long>

    @Query("DELETE FROM workspace_files WHERE fileName = :name")
    suspend fun deleteFileByName(name: String)

    @Query("DELETE FROM workspace_files")
    suspend fun clearAll()
}

@Dao
interface SavedCoderProjectDao {
    @Query("SELECT * FROM saved_coder_projects ORDER BY lastModifiedAt DESC")
    fun getAllProjects(): Flow<List<com.example.data.model.SavedCoderProjectEntity>>

    @Query("SELECT * FROM saved_coder_projects ORDER BY lastModifiedAt DESC")
    suspend fun getAllProjectsList(): List<com.example.data.model.SavedCoderProjectEntity>

    @Query("SELECT * FROM saved_coder_projects WHERE id = :id LIMIT 1")
    suspend fun getProjectById(id: String): com.example.data.model.SavedCoderProjectEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProject(project: com.example.data.model.SavedCoderProjectEntity): Long

    @Query("UPDATE saved_coder_projects SET filesJson = :filesJson, lastModifiedAt = :lastModifiedAt WHERE id = :id")
    suspend fun updateProjectFiles(id: String, filesJson: String, lastModifiedAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM saved_coder_projects WHERE id = :id")
    suspend fun deleteProject(id: String)

    @Query("DELETE FROM saved_coder_projects")
    suspend fun clearAll()
}

@Dao
interface ProjectMemoryDao {
    @Query("SELECT * FROM project_memory WHERE id = 'global_project_memory' LIMIT 1")
    fun getProjectMemoryFlow(): Flow<com.example.data.model.ProjectMemoryEntity?>

    @Query("SELECT * FROM project_memory WHERE id = 'global_project_memory' LIMIT 1")
    suspend fun getProjectMemory(): com.example.data.model.ProjectMemoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveProjectMemory(memory: com.example.data.model.ProjectMemoryEntity): Long
}

@Dao
interface AssistantConfigDao {
    @Query("SELECT * FROM assistant_config WHERE id = 'primary_assistant_config' LIMIT 1")
    fun getAssistantConfigFlow(): Flow<com.example.data.model.AssistantConfigEntity?>

    @Query("SELECT * FROM assistant_config WHERE id = 'primary_assistant_config' LIMIT 1")
    suspend fun getAssistantConfig(): com.example.data.model.AssistantConfigEntity?

    @Query("SELECT * FROM assistant_config WHERE id = :id LIMIT 1")
    suspend fun getConfigById(id: String): com.example.data.model.AssistantConfigEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveAssistantConfig(config: com.example.data.model.AssistantConfigEntity): Long

    @Update
    suspend fun updateAssistantConfig(config: com.example.data.model.AssistantConfigEntity)

    @Delete
    suspend fun deleteAssistantConfigEntity(config: com.example.data.model.AssistantConfigEntity)

    @Query("DELETE FROM assistant_config WHERE id = :id")
    suspend fun deleteConfigById(id: String = "primary_assistant_config")

    @Query("DELETE FROM assistant_config")
    suspend fun clearAssistantConfig()
}

@Dao
interface PromptCacheDao {
    @Query("SELECT * FROM prompt_cache WHERE cacheKey = :key LIMIT 1")
    suspend fun getCacheByKey(key: String): PromptCacheEntity?

    @Query("SELECT * FROM prompt_cache WHERE normalizedPrompt = :normalized LIMIT 1")
    suspend fun getCacheByNormalizedPrompt(normalized: String): PromptCacheEntity?

    @Query("SELECT * FROM prompt_cache ORDER BY hitCount DESC, lastAccessedAt DESC LIMIT :limit")
    fun getFrequentlyUsedPrompts(limit: Int = 50): Flow<List<PromptCacheEntity>>

    @Query("SELECT * FROM prompt_cache ORDER BY lastAccessedAt DESC LIMIT :limit")
    suspend fun getRecentCachedPrompts(limit: Int = 50): List<PromptCacheEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(entity: PromptCacheEntity)

    @Query("UPDATE prompt_cache SET hitCount = hitCount + 1, lastAccessedAt = :accessTime, avgLatencySavedMs = :latencySaved WHERE cacheKey = :key")
    suspend fun recordHit(key: String, accessTime: Long = System.currentTimeMillis(), latencySaved: Long = 1200L)

    @Query("DELETE FROM prompt_cache WHERE lastAccessedAt < :expiryTimestamp")
    suspend fun deleteOlderThan(expiryTimestamp: Long)

    @Query("DELETE FROM prompt_cache WHERE cacheKey = :key")
    suspend fun deleteByKey(key: String)

    @Query("DELETE FROM prompt_cache")
    suspend fun clearAll()

    @Query("SELECT SUM(hitCount) FROM prompt_cache")
    suspend fun getTotalCacheHits(): Int?

    @Query("SELECT COUNT(*) FROM prompt_cache")
    suspend fun getCachedCount(): Int

    @Query("SELECT SUM(avgLatencySavedMs * hitCount) FROM prompt_cache")
    suspend fun getTotalEstimatedLatencySavedMs(): Long?
}

@Dao
interface SystemConfigCacheDao {
    @Query("SELECT * FROM system_config_cache WHERE configKey = :key LIMIT 1")
    suspend fun getConfig(key: String): SystemConfigCacheEntity?

    @Query("SELECT * FROM system_config_cache ORDER BY lastUpdatedAt DESC")
    fun getAllConfigsFlow(): Flow<List<SystemConfigCacheEntity>>

    @Query("SELECT * FROM system_config_cache ORDER BY lastUpdatedAt DESC")
    suspend fun getAllConfigsList(): List<SystemConfigCacheEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveConfig(entity: SystemConfigCacheEntity)

    @Query("DELETE FROM system_config_cache WHERE configKey = :key")
    suspend fun deleteConfig(key: String)

    @Query("DELETE FROM system_config_cache")
    suspend fun clearAll()
}

@Dao
interface UserPreferencesDao {
    @Query("SELECT * FROM user_preferences WHERE id = 'primary_user_preferences' LIMIT 1")
    fun getUserPreferencesFlow(): Flow<UserPreferencesEntity?>

    @Query("SELECT * FROM user_preferences WHERE id = 'primary_user_preferences' LIMIT 1")
    suspend fun getUserPreferences(): UserPreferencesEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveUserPreferences(prefs: UserPreferencesEntity): Long

    @Update
    suspend fun updateUserPreferences(prefs: UserPreferencesEntity)

    @Query("DELETE FROM user_preferences WHERE id = :id")
    suspend fun deletePreferencesById(id: String = "primary_user_preferences")
}

@Dao
interface CommandHistoryDao {
    @Query("SELECT * FROM command_history ORDER BY timestamp DESC")
    fun getAllCommandHistory(): Flow<List<CommandHistoryEntity>>

    @Query("SELECT * FROM command_history ORDER BY timestamp DESC LIMIT :limit")
    fun getRecentCommands(limit: Int = 100): Flow<List<CommandHistoryEntity>>

    @Query("SELECT * FROM command_history WHERE commandText LIKE '%' || :query || '%' ORDER BY timestamp DESC")
    fun searchCommandHistory(query: String): Flow<List<CommandHistoryEntity>>

    @Query("SELECT * FROM command_history WHERE intentCategory = :category ORDER BY timestamp DESC")
    fun getCommandsByCategory(category: String): Flow<List<CommandHistoryEntity>>

    @Query("SELECT COUNT(*) FROM command_history")
    suspend fun getCommandCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCommand(command: CommandHistoryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCommands(commands: List<CommandHistoryEntity>): List<Long>

    @Query("DELETE FROM command_history WHERE id = :id")
    suspend fun deleteCommandById(id: Long)

    @Query("DELETE FROM command_history")
    suspend fun clearAllHistory()
}

@Dao
interface SessionDataDao {
    @Query("SELECT * FROM session_data WHERE isArchived = 0 ORDER BY lastActiveTime DESC")
    fun getActiveSessions(): Flow<List<SessionDataEntity>>

    @Query("SELECT * FROM session_data ORDER BY lastActiveTime DESC")
    fun getAllSessions(): Flow<List<SessionDataEntity>>

    @Query("SELECT * FROM session_data WHERE sessionId = :sessionId LIMIT 1")
    suspend fun getSessionById(sessionId: String): SessionDataEntity?

    @Query("SELECT * FROM session_data WHERE isArchived = 0 ORDER BY lastActiveTime DESC LIMIT 1")
    suspend fun getLatestActiveSession(): SessionDataEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveSession(session: SessionDataEntity): Long

    @Query("UPDATE session_data SET lastActiveTime = :lastActive, interactionCount = interactionCount + 1 WHERE sessionId = :sessionId")
    suspend fun touchSession(sessionId: String, lastActive: Long = System.currentTimeMillis())

    @Query("UPDATE session_data SET isArchived = 1 WHERE sessionId = :sessionId")
    suspend fun archiveSession(sessionId: String)

    @Query("DELETE FROM session_data WHERE sessionId = :sessionId")
    suspend fun deleteSession(sessionId: String)

    @Query("DELETE FROM session_data")
    suspend fun clearAllSessions()
}


