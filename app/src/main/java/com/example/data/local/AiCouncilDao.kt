package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.AiCouncilProposal
import kotlinx.coroutines.flow.Flow

@Dao
interface AiCouncilDao {

    @Query("SELECT * FROM ai_council_proposals ORDER BY createdTimestamp DESC")
    fun getAllProposalsFlow(): Flow<List<AiCouncilProposal>>

    @Query("SELECT * FROM ai_council_proposals WHERE status = 'PENDING_APPROVAL' ORDER BY createdTimestamp DESC")
    fun getPendingProposalsFlow(): Flow<List<AiCouncilProposal>>

    @Query("SELECT * FROM ai_council_proposals WHERE status = 'ACCEPTED_ACTIVE' ORDER BY createdTimestamp DESC")
    fun getActiveProposalsFlow(): Flow<List<AiCouncilProposal>>

    @Query("SELECT * FROM ai_council_proposals WHERE status = 'COMPLETED' ORDER BY updatedTimestamp DESC")
    fun getCompletedProposalsFlow(): Flow<List<AiCouncilProposal>>

    @Query("SELECT * FROM ai_council_proposals WHERE id = :id LIMIT 1")
    suspend fun getProposalById(id: String): AiCouncilProposal?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProposal(proposal: AiCouncilProposal)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProposals(proposals: List<AiCouncilProposal>)

    @Update
    suspend fun updateProposal(proposal: AiCouncilProposal)

    @Query("UPDATE ai_council_proposals SET status = :status, bossFeedback = :feedback, updatedTimestamp = :updatedTime WHERE id = :id")
    suspend fun updateProposalStatus(id: String, status: String, feedback: String, updatedTime: Long)

    @Query("UPDATE ai_council_proposals SET progressPercent = :progress, milestonesJson = :milestonesJson, updatedTimestamp = :updatedTime WHERE id = :id")
    suspend fun updateProposalProgress(id: String, progress: Int, milestonesJson: String, updatedTime: Long)

    @Query("DELETE FROM ai_council_proposals WHERE id = :id")
    suspend fun deleteProposal(id: String)

    @Query("DELETE FROM ai_council_proposals")
    suspend fun clearAllProposals()
}
