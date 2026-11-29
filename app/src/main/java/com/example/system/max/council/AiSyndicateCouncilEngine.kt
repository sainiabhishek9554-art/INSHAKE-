package com.example.system.max.council

import android.content.Context
import android.util.Log
import com.example.data.api.GeminiApiClient
import com.example.data.local.AiCouncilDao
import com.example.data.local.AppDatabase
import com.example.data.model.AiAgentPersona
import com.example.data.model.AiCouncilProposal
import com.example.data.model.ChamberSeatedParticipant
import com.example.data.model.CouncilDialogueTurn
import com.example.data.model.CouncilMeetingSession
import com.example.data.model.CouncilMilestoneItem
import com.example.data.model.CouncilTopicCategory
import com.example.data.repository.GeminiRepository
import com.example.data.repository.GeminiRepositoryImpl
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * Autonomous Multi-Agent AI Syndicate & Dynamic Chamber Engine.
 *
 * Coordinates all specialized AI capabilities (INSHAKE Prime, Coder AI, Image AI, Video Planner,
 * Receptionist AI, Cyber Defense, Hardware IoT, Language Tutor, Memory RAG, BioMax, Atlas Wealth, etc.)
 * in a collaborative discussion chamber with dynamic invite chaining, user interjections,
 * and executive proposal synthesis.
 */
class AiSyndicateCouncilEngine(
    private val context: Context,
    private val councilDao: AiCouncilDao = AppDatabase.getDatabase(context).aiCouncilDao(),
    private val geminiRepo: GeminiRepository = GeminiRepositoryImpl()
) {
    companion object {
        private const val TAG = "AiSyndicateCouncil"
    }

    val chamberRegistry: AiChamberRegistry = AiChamberRegistry(context, geminiRepo)

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val milestonesAdapter by lazy {
        val listType = Types.newParameterizedType(List::class.java, CouncilMilestoneItem::class.java)
        moshi.adapter<List<CouncilMilestoneItem>>(listType)
    }

    private val _activeSession = MutableStateFlow<CouncilMeetingSession?>(null)
    val activeSession = _activeSession.asStateFlow()

    private val _isDeliberating = MutableStateFlow(false)
    val isDeliberating = _isDeliberating.asStateFlow()

    private val _currentSpeaker = MutableStateFlow<AiAgentPersona?>(null)
    val currentSpeaker = _currentSpeaker.asStateFlow()

    init {
        CoroutineScope(Dispatchers.IO).launch {
            seedDefaultProposalsIfEmpty()
        }
    }

    fun getAllProposals(): Flow<List<AiCouncilProposal>> = councilDao.getAllProposalsFlow()
    fun getPendingProposals(): Flow<List<AiCouncilProposal>> = councilDao.getPendingProposalsFlow()
    fun getActiveProposals(): Flow<List<AiCouncilProposal>> = councilDao.getActiveProposalsFlow()
    fun getCompletedProposals(): Flow<List<AiCouncilProposal>> = councilDao.getCompletedProposalsFlow()

    suspend fun seedDefaultProposalsIfEmpty() = withContext(Dispatchers.IO) {
        try {
            val initialCheck = councilDao.getProposalById("health_circadian_001")
            if (initialCheck == null) {
                val seedList = listOf(
                    AiCouncilProposal(
                        id = "health_circadian_001",
                        title = "Neuro-Circadian Peak Performance Protocol",
                        category = "HEALTH",
                        summary = "BioMax & Nexus Guardian calibrated morning sunlight, cold exposure, zone-2 cardio, and 90-minute ultradian deep work blocks to maximize mental sharpness and eliminate cognitive fatigue.",
                        detailedBlueprint = """
                            # Neuro-Circadian Peak Performance Protocol
                            
                            ### 1. Morning Alignment (06:30 - 07:15)
                            - **Lux Receptor Priming**: 10-15 mins direct outdoor natural light exposure before touching screens.
                            - **Electrolyte Hydration**: 500ml pure water + 500mg pink Himalayan salt + lemon juice.
                            - **Cold Thermogenesis**: 60-90s cold shower spike for 250% sustained baseline dopamine elevation.
                            
                            ### 2. High-Performance Deep Work Waves
                            - **Wave 1 (08:30 - 10:30)**: High-leverage architecture & profitable project development. Zero notifications.
                            - **Bio-Break**: 10-minute spine decompression & eye focus reset (look at distant 20ft horizon).
                            - **Wave 2 (11:00 - 12:30)**: Strategic client communications & engineering sprint.
                            
                            ### 3. Evening Decompression & REM Architecture
                            - **Magnesium Glycinate**: 300mg + L-Theanine 200mg 45 mins before bedtime.
                            - **Zero Blue Light**: Switch device displays to monochrome amber tint past 21:30.
                        """.trimIndent(),
                        targetRoiOrHealthImpact = "+35% Deep Sleep (REM), 0% Afternoon Energy Crash, 2x Mental Clarity",
                        timeInvestmentRequired = "45 mins/day distributed in micro-routines",
                        riskLevel = "LOW",
                        executionDifficulty = "BEGINNER_FRIENDLY",
                        milestonesJson = serializeMilestones(listOf(
                            CouncilMilestoneItem(UUID.randomUUID().toString(), 1, "Establish Morning Lux & Hydration Routine", "Complete 5 consecutive mornings of outdoor light exposure + salt water hydration.", false, 3),
                            CouncilMilestoneItem(UUID.randomUUID().toString(), 2, "Implement Two 90-min Deep Work Ultradian Waves", "Schedule locked calendar blocks for high-value engineering with phone locked.", false, 2),
                            CouncilMilestoneItem(UUID.randomUUID().toString(), 3, "Configure Ambient Nighttime Blue-Light Cutoff", "Activate automatic night filters and 21:30 screen shutdown protocol.", false, 1)
                        )),
                        councilVerdict = "BioMax & INSHAKE Prime: Non-negotiable foundational upgrade. Superior physical energy is the single greatest multiplier for building wealth.",
                        status = "PENDING_APPROVAL",
                        createdTimestamp = System.currentTimeMillis() - 86400000L
                    ),
                    AiCouncilProposal(
                        id = "wealth_saas_002",
                        title = "Micro-SaaS AI Customer Call Receptionist Fleet",
                        category = "PROFITABLE_PROJECT",
                        summary = "Forge AI, Coder AI & Aria Receptionist engineered an autonomous B2B AI Voice Receptionist service for local businesses (clinics, law firms, contractors) offering 24/7 call qualification and calendar bookings at $199/month recurring.",
                        detailedBlueprint = """
                            # Micro-SaaS AI Customer Call Receptionist Fleet
                            
                            ### Value Proposition
                            - Local service businesses lose an average of $3,000/mo in missed inbound calls after-hours.
                            - INSHAKE voice triage answers in under 1 second, answers FAQs, qualifies leads, and locks Google Calendar slots.
                        """.trimIndent(),
                        targetRoiOrHealthImpact = "$2,500 - $4,500/month recurring cash flow with 10 clients",
                        timeInvestmentRequired = "2 hours/day during launch week",
                        riskLevel = "LOW",
                        executionDifficulty = "MODERATE",
                        milestonesJson = serializeMilestones(listOf(
                            CouncilMilestoneItem(UUID.randomUUID().toString(), 1, "Deploy Telephony Inbound Dispatch Endpoint", "Configure webhook for live caller transcripts and intent parsing.", false, 3),
                            CouncilMilestoneItem(UUID.randomUUID().toString(), 2, "Build Interactive Demo & Calendar Sync", "Connect Google Calendar API for automated bookings.", false, 2),
                            CouncilMilestoneItem(UUID.randomUUID().toString(), 3, "Acquire First 5 Paid Subscriptions", "Direct demo outreach to local clinics and service businesses.", false, 5)
                        )),
                        councilVerdict = "Coder AI & Aria Receptionist: Instant product-market fit leveraging INSHAKE's real-time telephony architecture.",
                        status = "PENDING_APPROVAL",
                        createdTimestamp = System.currentTimeMillis() - 43200000L
                    )
                )
                councilDao.insertProposals(seedList)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error seeding default proposals", e)
        }
    }

    fun clearActiveSession() {
        _activeSession.value = null
        _isDeliberating.value = false
        _currentSpeaker.value = null
    }

    /**
     * Executes an Advanced Multi-Agent Chamber Deliberation with dynamic invite chaining.
     */
    fun startDynamicChamberDebate(
        category: CouncilTopicCategory,
        customPrompt: String = "",
        selectedParticipantIds: List<String>? = null,
        isAutoPick: Boolean = true,
        maxDepth: Int = 3,
        maxParticipants: Int = 5,
        speedMultiplier: Float = 1.0f
    ): Flow<CouncilDialogueTurn> = flow {
        _isDeliberating.value = true
        val sessionId = UUID.randomUUID().toString()
        val topicTitle = if (customPrompt.isNotBlank()) {
            if (customPrompt.length > 50) customPrompt.take(47) + "..." else customPrompt
        } else {
            when (category) {
                CouncilTopicCategory.HEALTH_LONGEVITY -> "Bio-Health & Longevity Optimization"
                CouncilTopicCategory.WEALTH_CREATION -> "High-Yield Autonomous Wealth Architecture"
                CouncilTopicCategory.PROFITABLE_VENTURE -> "Venture Blueprint: Rapidly Monetizable AI Platform"
                CouncilTopicCategory.HOLISTIC_LIFE_MATRIX -> "360° Holistic Life Synthesis"
                CouncilTopicCategory.CUSTOM_MANDATE -> "Custom Strategic Mandate"
            }
        }

        // Determine Starter Participants
        val starterParticipants: List<AiChamberParticipant> = if (!selectedParticipantIds.isNullOrEmpty()) {
            selectedParticipantIds.mapNotNull { chamberRegistry.getParticipant(it) }
        } else if (isAutoPick) {
            chamberRegistry.autoPickStarterParticipants(customPrompt.ifBlank { topicTitle })
        } else {
            listOf(
                chamberRegistry.getParticipant(AiAgentPersona.INSHAKE_PRIME.agentId)!!,
                chamberRegistry.getParticipant(AiAgentPersona.CODER_AI.agentId)!!
            )
        }

        val seatedMap = mutableMapOf<String, ChamberSeatedParticipant>()
        for (starter in starterParticipants) {
            seatedMap[starter.id] = ChamberSeatedParticipant(
                agentId = starter.id,
                agentName = starter.displayName,
                roleTitle = starter.roleTitle,
                badge = starter.badge,
                colorHex = starter.colorHex,
                isInitialStarter = true,
                invitedByAgentId = null,
                turnsCount = 0
            )
        }

        var currentSession = CouncilMeetingSession(
            sessionId = sessionId,
            topicTitle = topicTitle,
            category = category,
            prompt = customPrompt,
            turns = emptyList(),
            activeParticipants = seatedMap.values.toList(),
            isAutoPickMode = isAutoPick
        )
        _activeSession.value = currentSession

        val turnsList = mutableListOf<CouncilDialogueTurn>()
        var totalInvites = 0
        val delayMs = (1100L / speedMultiplier.coerceAtLeast(0.5f)).toLong()

        // Phase 1: Starters Speak
        for (participant in starterParticipants) {
            if (!_isDeliberating.value) break
            _currentSpeaker.value = participant.persona

            val response = participant.respond(
                topic = currentSession.topicTitle,
                conversationHistory = turnsList,
                askedBy = "System Initiator",
                specificQuestion = null,
                availableParticipants = chamberRegistry.getAllParticipants()
            )

            val turn = CouncilDialogueTurn(
                turnId = UUID.randomUUID().toString(),
                speakerId = participant.id,
                speakerName = participant.displayName,
                speakerRole = participant.roleTitle,
                speakerBadge = participant.badge,
                speakerColorHex = participant.colorHex,
                messageText = response.messageText,
                keyTakeaway = response.keyTakeaway,
                thoughtProcess = response.thoughtProcess,
                stance = response.stance,
                confidenceScore = response.confidenceScore,
                invitedByAgentId = null,
                invitedByName = null,
                inviteReason = null,
                specificQuestion = null,
                inviteChainDepth = 0
            )

            turnsList.add(turn)
            val seated = seatedMap[participant.id]
            if (seated != null) {
                seatedMap[participant.id] = seated.copy(turnsCount = seated.turnsCount + 1)
            }
            currentSession = currentSession.copy(
                turns = turnsList.toList(),
                activeParticipants = seatedMap.values.toList(),
                totalInvitesCount = totalInvites
            )
            _activeSession.value = currentSession
            emit(turn)
            delay(delayMs)

            // Process Dynamic Invite if triggered
            var currentInvite = response.invitation
            var currentDepth = 0
            var inviter = participant

            while (currentInvite != null && currentDepth < maxDepth && totalInvites < (maxParticipants - starterParticipants.size) && _isDeliberating.value) {
                val targetParticipant = chamberRegistry.getParticipant(currentInvite.targetParticipantId)
                if (targetParticipant != null && targetParticipant.id != inviter.id) {
                    currentDepth++
                    totalInvites++

                    // Seat the invited participant in the room if not already seated
                    if (!seatedMap.containsKey(targetParticipant.id)) {
                        seatedMap[targetParticipant.id] = ChamberSeatedParticipant(
                            agentId = targetParticipant.id,
                            agentName = targetParticipant.displayName,
                            roleTitle = targetParticipant.roleTitle,
                            badge = targetParticipant.badge,
                            colorHex = targetParticipant.colorHex,
                            isInitialStarter = false,
                            invitedByAgentId = inviter.id,
                            turnsCount = 0
                        )
                    }

                    _currentSpeaker.value = targetParticipant.persona

                    val invitedResponse = targetParticipant.respond(
                        topic = currentSession.topicTitle,
                        conversationHistory = turnsList,
                        askedBy = inviter.displayName,
                        specificQuestion = currentInvite.specificQuestion,
                        availableParticipants = chamberRegistry.getAllParticipants()
                    )

                    val invitedTurn = CouncilDialogueTurn(
                        turnId = UUID.randomUUID().toString(),
                        speakerId = targetParticipant.id,
                        speakerName = targetParticipant.displayName,
                        speakerRole = targetParticipant.roleTitle,
                        speakerBadge = targetParticipant.badge,
                        speakerColorHex = targetParticipant.colorHex,
                        messageText = invitedResponse.messageText,
                        keyTakeaway = invitedResponse.keyTakeaway,
                        thoughtProcess = invitedResponse.thoughtProcess,
                        stance = invitedResponse.stance,
                        confidenceScore = invitedResponse.confidenceScore,
                        invitedByAgentId = inviter.id,
                        invitedByName = inviter.displayName,
                        inviteReason = currentInvite.reason,
                        specificQuestion = currentInvite.specificQuestion,
                        inviteChainDepth = currentDepth
                    )

                    turnsList.add(invitedTurn)
                    val seatedInvited = seatedMap[targetParticipant.id]
                    if (seatedInvited != null) {
                        seatedMap[targetParticipant.id] = seatedInvited.copy(turnsCount = seatedInvited.turnsCount + 1)
                    }
                    currentSession = currentSession.copy(
                        turns = turnsList.toList(),
                        activeParticipants = seatedMap.values.toList(),
                        totalInvitesCount = totalInvites
                    )
                    _activeSession.value = currentSession
                    emit(invitedTurn)
                    delay(delayMs)

                    // Check if invited participant itself triggers further invite
                    inviter = targetParticipant
                    currentInvite = invitedResponse.invitation
                } else {
                    break
                }
            }
        }

        // Final Executive Consensus Synthesis by INSHAKE Prime
        _currentSpeaker.value = AiAgentPersona.INSHAKE_PRIME
        val primeParticipant = chamberRegistry.getParticipant(AiAgentPersona.INSHAKE_PRIME.agentId)!!
        val synthesisResponse = primeParticipant.respond(
            topic = currentSession.topicTitle,
            conversationHistory = turnsList,
            askedBy = "Consensus Engine",
            specificQuestion = "Reconcile all active participant contributions into an undeniable, unified Executive Blueprint for Master Abhishek Saini.",
            availableParticipants = chamberRegistry.getAllParticipants()
        )

        val finalTurn = CouncilDialogueTurn(
            turnId = UUID.randomUUID().toString(),
            speakerId = primeParticipant.id,
            speakerName = primeParticipant.displayName,
            speakerRole = primeParticipant.roleTitle,
            speakerBadge = primeParticipant.badge,
            speakerColorHex = primeParticipant.colorHex,
            messageText = synthesisResponse.messageText,
            keyTakeaway = "Consensus achieved: Action blueprint finalized for Master Abhishek.",
            thoughtProcess = "Harmonized all specialist vectors into unanimous execution milestones.",
            stance = "CONSENSUS_SYNTHESIS",
            confidenceScore = 98,
            isSynthesizedConclusion = true
        )

        turnsList.add(finalTurn)
        val proposal = synthesizeProposalFromSession(currentSession.copy(turns = turnsList))
        councilDao.insertProposal(proposal)

        currentSession = currentSession.copy(
            turns = turnsList.toList(),
            activeParticipants = seatedMap.values.toList(),
            consensusSummary = proposal.councilVerdict,
            generatedProposalId = proposal.id,
            isCompleted = true,
            totalInvitesCount = totalInvites
        )
        _activeSession.value = currentSession
        emit(finalTurn)

        _isDeliberating.value = false
        _currentSpeaker.value = null
    }.flowOn(Dispatchers.IO)

    /**
     * Backward-compatible delegation to startCouncilDeliberation
     */
    fun startCouncilDeliberation(
        category: CouncilTopicCategory,
        customPrompt: String = "",
        speedMultiplier: Float = 1.0f,
        existingTurns: List<CouncilDialogueTurn> = emptyList()
    ): Flow<CouncilDialogueTurn> {
        return startDynamicChamberDebate(
            category = category,
            customPrompt = customPrompt,
            isAutoPick = true,
            speedMultiplier = speedMultiplier
        )
    }

    /**
     * Injects a user interjection/mandate into the live chamber discussion
     */
    suspend fun interveneInChamber(userMessage: String) = withContext(Dispatchers.IO) {
        val session = _activeSession.value ?: return@withContext
        val turns = session.turns.toMutableList()

        val userTurn = CouncilDialogueTurn(
            turnId = UUID.randomUUID().toString(),
            speakerId = "master_abhishek",
            speakerName = "Master Abhishek Saini",
            speakerRole = "Supreme Boss & Architect",
            speakerBadge = "BOSS-MANDATE",
            speakerColorHex = 0xFFFFD700,
            messageText = userMessage,
            keyTakeaway = "Boss interjection acknowledged by all active agents.",
            thoughtProcess = "Direct human command injected into syndicate context.",
            stance = "EXECUTIVE_MANDATE",
            isUserIntervention = true
        )
        turns.add(userTurn)
        _activeSession.value = session.copy(turns = turns)

        // Prompt INSHAKE Prime to instantly acknowledge and realign the discussion
        val prime = chamberRegistry.getParticipant(AiAgentPersona.INSHAKE_PRIME.agentId)
        if (prime != null) {
            val reply = prime.respond(
                topic = session.topicTitle,
                conversationHistory = turns,
                askedBy = "Master Abhishek Saini",
                specificQuestion = "Acknowledge Boss mandate and instruct the active chamber specialists how to adapt: \"$userMessage\""
            )
            val primeTurn = CouncilDialogueTurn(
                turnId = UUID.randomUUID().toString(),
                speakerId = prime.id,
                speakerName = prime.displayName,
                speakerRole = prime.roleTitle,
                speakerBadge = prime.badge,
                speakerColorHex = prime.colorHex,
                messageText = reply.messageText,
                keyTakeaway = "Syndicate realigned to Boss instruction.",
                thoughtProcess = "Re-indexing all deliberation vectors to comply with Boss mandate.",
                stance = "CONSENSUS_SYNTHESIS",
                confidenceScore = 99
            )
            turns.add(primeTurn)
            _activeSession.value = session.copy(turns = turns)
        }
    }

    private fun synthesizeProposalFromSession(session: CouncilMeetingSession): AiCouncilProposal {
        val proposalId = "prop_" + UUID.randomUUID().toString().take(8)
        val categoryStr = when (session.category) {
            CouncilTopicCategory.HEALTH_LONGEVITY -> "HEALTH"
            CouncilTopicCategory.WEALTH_CREATION -> "WEALTH"
            CouncilTopicCategory.PROFITABLE_VENTURE -> "PROFITABLE_PROJECT"
            CouncilTopicCategory.HOLISTIC_LIFE_MATRIX -> "HOLISTIC"
            CouncilTopicCategory.CUSTOM_MANDATE -> "CUSTOM_MANDATE"
        }

        val title = if (session.prompt.isNotBlank() && session.prompt.length < 50) {
            "Council Plan: " + session.prompt.replaceFirstChar { it.uppercase() }
        } else {
            session.topicTitle
        }

        val participantsNames = session.activeParticipants.joinToString(", ") { it.agentName }
        val summary = "Synthesized collaboratively by INSHAKE AI Syndicate ($participantsNames). A multi-agent action blueprint optimized for ROI, technical rigor, and execution speed."

        val detailedBlueprint = buildString {
            appendLine("# Executive Council Action Blueprint: $title")
            appendLine()
            appendLine("### Deliberation Transcript & Dynamic Contributions")
            session.turns.forEach { turn ->
                val prefix = if (turn.isDynamicallyInvited) "[Invited by ${turn.invitedByName} for: ${turn.inviteReason}] " else ""
                appendLine("- **${turn.speakerName}** ($prefix${turn.speakerRole}): ${turn.messageText}")
            }
            appendLine()
            appendLine("### Strategic Execution Milestones")
            appendLine("1. **Phase 1: Zero-Friction Setup** — Scaffolding core architecture & bio-rhythm boundaries.")
            appendLine("2. **Phase 2: High-Leverage Build** — Deploying automated systems, UI styling, and telephony flows.")
            appendLine("3. **Phase 3: Autonomous Scaling** — Locking in recurring value loops with zero cognitive fatigue.")
        }

        val milestones = listOf(
            CouncilMilestoneItem(UUID.randomUUID().toString(), 1, "Initialize Core System Scaffolding", "Set up necessary APIs, project repository, and daily schedule.", false, 2),
            CouncilMilestoneItem(UUID.randomUUID().toString(), 2, "Deploy High-Leverage Prototype / Routine", "Execute first sprint and validate unit economics or physiological metrics.", false, 4),
            CouncilMilestoneItem(UUID.randomUUID().toString(), 3, "Scale Revenue & Lock In Autonomous Flow", "Onboard users / lock in recurring habits with zero daily maintenance.", false, 7)
        )

        return AiCouncilProposal(
            id = proposalId,
            title = title,
            category = categoryStr,
            summary = summary,
            detailedBlueprint = detailedBlueprint,
            targetRoiOrHealthImpact = "Estimated $2,500 - $5,000/mo cash flow + 30% cognitive endurance boost",
            timeInvestmentRequired = "1.5 hours/day in focused morning sprints",
            riskLevel = "LOW",
            executionDifficulty = "MODERATE",
            milestonesJson = serializeMilestones(milestones),
            councilVerdict = "Unanimous Syndicate Approval: $summary",
            status = "PENDING_APPROVAL",
            createdTimestamp = System.currentTimeMillis()
        )
    }

    suspend fun acceptProposal(proposalId: String, bossNote: String = "Approved by Master Abhishek.") = withContext(Dispatchers.IO) {
        councilDao.updateProposalStatus(
            id = proposalId,
            status = "ACCEPTED_ACTIVE",
            feedback = bossNote,
            updatedTime = System.currentTimeMillis()
        )
    }

    suspend fun rejectProposal(proposalId: String, reason: String = "Archived by Boss.") = withContext(Dispatchers.IO) {
        councilDao.updateProposalStatus(
            id = proposalId,
            status = "REJECTED_ARCHIVED",
            feedback = reason,
            updatedTime = System.currentTimeMillis()
        )
    }

    suspend fun toggleMilestone(proposalId: String, milestoneId: String) = withContext(Dispatchers.IO) {
        val proposal = councilDao.getProposalById(proposalId) ?: return@withContext
        val milestones = deserializeMilestones(proposal.milestonesJson).toMutableList()
        val index = milestones.indexOfFirst { it.id == milestoneId }
        if (index != -1) {
            val item = milestones[index]
            milestones[index] = item.copy(isCompleted = !item.isCompleted)
            val completedCount = milestones.count { it.isCompleted }
            val progressPercent = if (milestones.isNotEmpty()) (completedCount * 100) / milestones.size else 0
            val newStatus = if (progressPercent >= 100) "COMPLETED" else proposal.status
            councilDao.updateProposalProgress(
                id = proposalId,
                progress = progressPercent,
                milestonesJson = serializeMilestones(milestones),
                updatedTime = System.currentTimeMillis()
            )
            if (newStatus != proposal.status) {
                councilDao.updateProposalStatus(proposalId, newStatus, proposal.bossFeedback, System.currentTimeMillis())
            }
        }
    }

    fun deserializeMilestones(json: String): List<CouncilMilestoneItem> {
        return try {
            milestonesAdapter.fromJson(json) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun serializeMilestones(list: List<CouncilMilestoneItem>): String {
        return try {
            milestonesAdapter.toJson(list)
        } catch (e: Exception) {
            "[]"
        }
    }

    fun generateExportReport(proposal: AiCouncilProposal): String {
        val milestones = deserializeMilestones(proposal.milestonesJson)
        return buildString {
            appendLine("# ⚡ INSHAKE AI SYNDICATE EXECUTIVE PROPOSAL")
            appendLine("## ${proposal.title}")
            appendLine("**Category**: ${proposal.category} | **Status**: ${proposal.status}")
            appendLine("**Target ROI / Vitality Impact**: ${proposal.targetRoiOrHealthImpact}")
            appendLine("**Daily Time Investment**: ${proposal.timeInvestmentRequired}")
            appendLine("**Risk Level**: ${proposal.riskLevel} | **Execution Difficulty**: ${proposal.executionDifficulty}")
            appendLine()
            appendLine("### Summary")
            appendLine(proposal.summary)
            appendLine()
            appendLine("### Council Verdict")
            appendLine(proposal.councilVerdict)
            appendLine()
            appendLine("### Actionable Milestones")
            milestones.forEach { m ->
                val check = if (m.isCompleted) "[X]" else "[ ]"
                appendLine("$check Step ${m.stepNumber}: **${m.title}** (${m.estimatedDays} days)")
                appendLine("    ${m.description}")
            }
            appendLine()
            appendLine("### Full Blueprint")
            appendLine(proposal.detailedBlueprint)
        }
    }
}
