package com.example.system.max.council

import com.example.data.model.AiAgentPersona
import com.example.data.model.CouncilDialogueTurn
import org.json.JSONObject

/**
 * Standard Chamber Participant Interface.
 * Implemented by all sovereign AI modules to participate in the collaborative discussion chamber.
 */
interface AiChamberParticipant {
    val id: String
    val persona: AiAgentPersona
    val displayName: String
    val roleTitle: String
    val badge: String
    val colorHex: Long
    val expertiseDescription: String
    val systemPrompt: String

    /**
     * Called when this AI participant is requested to speak in the chamber.
     *
     * @param topic The core topic or mandate of the session.
     * @param conversationHistory The full chronological discussion so far.
     * @param askedBy The agentId or "user" who asked this AI to respond.
     * @param specificQuestion If dynamically invited, the specific question/sub-problem targeted for this AI's expertise.
     * @param availableParticipants List of other participants in the syndicate that can be invited if needed.
     */
    suspend fun respond(
        topic: String,
        conversationHistory: List<CouncilDialogueTurn>,
        askedBy: String?,
        specificQuestion: String? = null,
        availableParticipants: List<AiChamberParticipant> = emptyList()
    ): ChamberResponse
}

/**
 * Structured response produced by a chamber participant.
 */
data class ChamberResponse(
    val messageText: String,
    val thoughtProcess: String? = null,
    val keyTakeaway: String? = null,
    val stance: String? = null,
    val confidenceScore: Int = 92,
    val invitation: ChamberInviteRequest? = null,
    val isReadyForConclusion: Boolean = false
)

/**
 * Dynamic Tool Call Request: `invite_participant(id, reason, specific_question)`
 */
data class ChamberInviteRequest(
    val targetParticipantId: String,
    val reason: String,
    val specificQuestion: String
) {
    fun toJson(): JSONObject {
        return JSONObject().apply {
            put("targetParticipantId", targetParticipantId)
            put("reason", reason)
            put("specificQuestion", specificQuestion)
        }
    }
}
