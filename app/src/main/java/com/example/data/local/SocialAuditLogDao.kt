package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.SocialAuditLogEntity
import kotlinx.coroutines.flow.Flow

/**
 * Room Data Access Object for local social actions audit log.
 */
@Dao
interface SocialAuditLogDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: SocialAuditLogEntity): Long

    @Query("SELECT * FROM social_audit_logs ORDER BY timestamp DESC LIMIT :limit")
    fun getRecentLogs(limit: Int = 50): Flow<List<SocialAuditLogEntity>>

    @Query("SELECT * FROM social_audit_logs ORDER BY timestamp DESC LIMIT :limit")
    suspend fun getRecentLogsList(limit: Int = 50): List<SocialAuditLogEntity>

    @Query("SELECT COUNT(*) FROM social_audit_logs WHERE app = :app AND timestamp >= :sinceTimestamp")
    suspend fun countActionsSince(app: String, sinceTimestamp: Long): Int

    @Query("SELECT * FROM social_audit_logs WHERE app = :app ORDER BY timestamp DESC LIMIT :limit")
    fun getLogsForApp(app: String, limit: Int = 30): Flow<List<SocialAuditLogEntity>>

    @Query("DELETE FROM social_audit_logs WHERE timestamp < :cutoffTimestamp")
    suspend fun pruneOldLogs(cutoffTimestamp: Long): Int
}
