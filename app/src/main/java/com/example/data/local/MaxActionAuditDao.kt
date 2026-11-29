package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.MaxActionAuditLogEntity
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object for MAX Action Audit Logs.
 */
@Dao
interface MaxActionAuditDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuditLog(log: MaxActionAuditLogEntity): Long

    @Query("SELECT * FROM max_action_audit_logs ORDER BY timestamp DESC LIMIT :limit")
    fun getAllLogsFlow(limit: Int = 100): Flow<List<MaxActionAuditLogEntity>>

    @Query("SELECT * FROM max_action_audit_logs ORDER BY timestamp DESC LIMIT :limit")
    suspend fun getAllLogs(limit: Int = 100): List<MaxActionAuditLogEntity>

    @Query("SELECT * FROM max_action_audit_logs WHERE id = :id LIMIT 1")
    suspend fun getLogById(id: Long): MaxActionAuditLogEntity?

    @Query("UPDATE max_action_audit_logs SET isUndone = 1 WHERE id = :id")
    suspend fun markAsUndone(id: Long)

    @Query("DELETE FROM max_action_audit_logs")
    suspend fun clearAllAuditLogs()
}
