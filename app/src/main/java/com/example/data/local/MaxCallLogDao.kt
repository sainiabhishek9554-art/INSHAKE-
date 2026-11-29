package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.MaxCallLogEntity
import kotlinx.coroutines.flow.Flow

/**
 * Room Data Access Object for querying and persisting MAX call logs.
 */
@Dao
interface MaxCallLogDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCallLog(log: MaxCallLogEntity): Long

    @Query("SELECT * FROM max_call_logs ORDER BY timestamp DESC LIMIT :limit")
    fun getRecentCallLogs(limit: Int = 50): Flow<List<MaxCallLogEntity>>

    @Query("SELECT * FROM max_call_logs WHERE phoneNumber = :number ORDER BY timestamp DESC LIMIT 10")
    suspend fun getCallLogsForNumber(number: String): List<MaxCallLogEntity>

    @Query("SELECT COUNT(*) FROM max_call_logs WHERE callType = 'SCREENED_SPAM'")
    fun getScreenedSpamCount(): Flow<Int>

    @Query("DELETE FROM max_call_logs")
    suspend fun clearAllCallLogs()
}
