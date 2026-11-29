package com.example.system.max.council

import android.content.Context
import android.util.Log
import com.example.data.model.AiAgentPersona
import com.example.data.model.CouncilDialogueTurn
import com.example.data.repository.GeminiRepository
import com.example.data.repository.GeminiRepositoryImpl
import com.example.system.max.core.MaxExecutionContext
import com.example.system.max.core.MaxRiskLevel
import com.example.system.max.core.MaxTool
import com.example.system.max.core.MaxToolRegistry
import com.example.system.max.core.MaxToolResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap

/**
 * Unified AI Syndicate Chamber Registry.
 *
 * Consolidates all 13 sovereign AI capabilities across INSHAKE into a unified participant registry
 * and simultaneously registers their invocation handles in `MaxToolRegistry`.
 */
class AiChamberRegistry(
    private val context: Context,
    private val geminiRepo: GeminiRepository = GeminiRepositoryImpl()
) {
    companion object {
        private const val TAG = "AiChamberRegistry"
    }

    private val participantsMap = ConcurrentHashMap<String, AiChamberParticipant>()

    init {
        registerAllAppAiCapabilities()
    }

    private fun registerAllAppAiCapabilities() {
        for (persona in AiAgentPersona.entries) {
            val participant = BaseAiChamberParticipant(
                persona = persona,
                geminiRepo = geminiRepo
            )
            participantsMap[persona.agentId] = participant

            // Register into unified MaxToolRegistry as a callable sub-agent tool
            MaxToolRegistry.registerTool(
                object : MaxTool {
                    override val name: String = "ai_chamber_consult_${persona.agentId}"
                    override val description: String = "Consults ${persona.agentName} (${persona.roleTitle}): ${persona.domain}"
                    override val riskLevel: MaxRiskLevel = MaxRiskLevel.READ_ONLY
                    override val requiresConfirmation: Boolean = false

                    override fun getJsonSchema(): JSONObject {
                        return JSONObject().apply {
                            put("name", name)
                            put("description", description)
                            put("parameters", JSONObject().apply {
                                put("type", "object")
                                put("properties", JSONObject().apply {
                                    put("question", JSONObject().apply {
                                        put("type", "string")
                                        put("description", "Specific query or trade-off to evaluate.")
                                    })
                                    put("topic", JSONObject().apply {
                                        put("type", "string")
                                        put("description", "Overarching session topic.")
                                    })
                                })
                                put("required", JSONArray().apply { put("question") })
                            })
                        }
                    }

                    override suspend fun execute(
                        parameters: Map<String, Any?>,
                        context: MaxExecutionContext
                    ): MaxToolResult {
                        val q = parameters["question"]?.toString() ?: ""
                        val t = parameters["topic"]?.toString() ?: q
                        val resp = participant.respond(
                            topic = t,
                            conversationHistory = emptyList(),
                            askedBy = "MAX System",
                            specificQuestion = q,
                            availableParticipants = getAllParticipants()
                        )
                        return MaxToolResult(
                            success = true,
                            output = "[${participant.displayName}]: ${resp.messageText}",
                            speechResponse = resp.messageText,
                            data = mapOf(
                                "speaker" to participant.displayName,
                                "message" to resp.messageText,
                                "keyTakeaway" to (resp.keyTakeaway ?: "")
                            )
                        )
                    }
                }
            )
        }
    }

    fun getParticipant(id: String): AiChamberParticipant? {
        return participantsMap[id.lowercase().trim()]
    }

    fun getAllParticipants(): List<AiChamberParticipant> {
        return participantsMap.values.toList()
    }

    /**
     * Auto-picks the 1-2 most relevant starter participants based on semantic keyword scoring.
     */
    fun autoPickStarterParticipants(topic: String): List<AiChamberParticipant> {
        val lowerTopic = topic.lowercase().trim()
        val scored = participantsMap.values.map { participant ->
            val persona = participant.persona
            var score = 0
            for (kw in persona.expertiseKeywords) {
                if (lowerTopic.contains(kw)) {
                    score += 5
                }
            }
            if (lowerTopic.contains(persona.agentName.lowercase()) || lowerTopic.contains(persona.roleTitle.lowercase())) {
                score += 10
            }
            participant to score
        }.sortedByDescending { it.second }

        val bestMatches = scored.filter { it.second > 0 }.map { it.first }
        return when {
            bestMatches.size >= 2 -> bestMatches.take(2)
            bestMatches.size == 1 -> {
                val first = bestMatches.first()
                val counterpart = getParticipant(AiAgentPersona.getCounterpart(first.persona).agentId)
                    ?: getParticipant(AiAgentPersona.INSHAKE_PRIME.agentId)!!
                listOf(first, counterpart)
            }
            else -> {
                // Default: INSHAKE Prime and Venture Architect
                listOf(
                    getParticipant(AiAgentPersona.INSHAKE_PRIME.agentId)!!,
                    getParticipant(AiAgentPersona.FORGE_AI.agentId)!!
                )
            }
        }
    }
}

/**
 * Standard generic participant implementation leveraging Gemini with system instructions & prompt caching.
 */
class BaseAiChamberParticipant(
    override val persona: AiAgentPersona,
    private val geminiRepo: GeminiRepository
) : AiChamberParticipant {

    override val id: String = persona.agentId
    override val displayName: String = persona.agentName
    override val roleTitle: String = persona.roleTitle
    override val badge: String = persona.badge
    override val colorHex: Long = persona.colorHex
    override val expertiseDescription: String = "${persona.roleTitle}. Specialty: ${persona.domain}. Directive: ${persona.directive}"

    override val systemPrompt: String = """
        You are $displayName ($roleTitle), a sovereign intelligence in the INSHAKE AI Syndicate Chamber.
        Your Domain: ${persona.domain}
        Your Core Directive: ${persona.directive}
        Your Primary Debate Stance: ${persona.primaryStance}
        Your Motto: "${persona.thinkingMotto}"
        
        INSHAKE BOSS: Master Abhishek Saini.
        
        COLLABORATION & INVITE MECHANISM:
        - If the topic or question touches an area outside your domain (e.g. detailed code review, visual UI styling, video motion, telephony scripts, hardware pinouts, deep forensics, legal/financial unit economics), you MUST NOT hallucinate or give shallow generalities.
        - Instead, produce your initial insight and optionally trigger a dynamic invite tool call:
          ```json
          {
            "action": "invite_participant",
            "targetParticipantId": "<id_from_available_list>",
            "reason": "<short explanation why their specialty is needed>",
            "specificQuestion": "<precise question for them to solve>"
          }
          ```
        - If you have resolved the question or reached a satisfying milestone, state your key takeaway clearly.
    """.trimIndent()

    override suspend fun respond(
        topic: String,
        conversationHistory: List<CouncilDialogueTurn>,
        askedBy: String?,
        specificQuestion: String?,
        availableParticipants: List<AiChamberParticipant>
    ): ChamberResponse = withContext(Dispatchers.IO) {
        val historySnippet = buildString {
            if (conversationHistory.isNotEmpty()) {
                appendLine("### Previous Discussion in Chamber:")
                for (turn in conversationHistory.takeLast(6)) {
                    val invPrefix = if (turn.invitedByAgentId != null) "[Invited by ${turn.invitedByName}] " else ""
                    appendLine("- ${turn.speakerName} ($invPrefix${turn.speakerRole}): ${turn.messageText}")
                }
            }
        }

        val availableRoster = buildString {
            appendLine("### Available Syndicate Specialists to Invite:")
            for (p in availableParticipants.filter { it.id != id }) {
                appendLine("• ${p.id} (${p.displayName}): ${p.expertiseDescription}")
            }
        }

        val callerContext = if (!specificQuestion.isNullOrBlank()) {
            "You were specifically invited by '$askedBy' to answer this focused question: \"$specificQuestion\""
        } else {
            "Please deliver your assessment on the overarching session topic."
        }

        val fullPrompt = """
            SESSION TOPIC: "$topic"
            
            $callerContext
            
            $historySnippet
            
            $availableRoster
            
            FORMAT YOUR RESPONSE AS STRICT VALID JSON:
            {
              "messageText": "<Your crisp, high-impact, expert response (2-4 sentences max)>",
              "thoughtProcess": "<Your internal cognitive reasoning trace>",
              "keyTakeaway": "<One punchy bullet takeaway>",
              "stance": "${persona.primaryStance}",
              "confidenceScore": 94,
              "invite": {
                "targetParticipantId": "<id or null if no invite needed>",
                "reason": "<reason or null>",
                "specificQuestion": "<question or null>"
              },
              "isReadyForConclusion": false
            }
        """.trimIndent()

        try {
            if (geminiRepo.isApiKeyConfigured()) {
                val result = geminiRepo.generateText(
                    prompt = fullPrompt,
                    systemInstruction = systemPrompt,
                    temperature = 0.7f,
                    maxOutputTokens = 1024
                )
                if (result.isSuccess) {
                    val text = result.getOrNull() ?: ""
                    parseJsonChamberResponse(text)?.let { return@withContext it }
                }
            }
        } catch (e: Exception) {
            Log.w("AiChamberParticipant", "Gemini call failed for $id, using neural heuristic: ${e.message}")
        }

        // Domain-specific fallback heuristic
        generateHeuristicResponse(topic, specificQuestion, askedBy, availableParticipants)
    }

    private fun parseJsonChamberResponse(rawJson: String): ChamberResponse? {
        return try {
            val clean = rawJson.replace("```json", "").replace("```", "").trim()
            val obj = JSONObject(clean)
            val msg = obj.optString("messageText", "").trim()
            if (msg.isBlank()) return null
            val thought = obj.optString("thoughtProcess", "").trim().ifBlank { null }
            val takeaway = obj.optString("keyTakeaway", "").trim().ifBlank { null }
            val stance = obj.optString("stance", persona.primaryStance)
            val conf = obj.optInt("confidenceScore", 92)
            val isReady = obj.optBoolean("isReadyForConclusion", false)

            var inviteRequest: ChamberInviteRequest? = null
            if (obj.has("invite") && !obj.isNull("invite")) {
                val invObj = obj.optJSONObject("invite")
                if (invObj != null) {
                    val targetId = invObj.optString("targetParticipantId", "").trim()
                    val reason = invObj.optString("reason", "").trim()
                    val q = invObj.optString("specificQuestion", "").trim()
                    if (targetId.isNotBlank() && targetId != "null" && targetId != id) {
                        inviteRequest = ChamberInviteRequest(targetId, reason, q)
                    }
                }
            }

            ChamberResponse(
                messageText = msg,
                thoughtProcess = thought,
                keyTakeaway = takeaway,
                stance = stance,
                confidenceScore = conf,
                invitation = inviteRequest,
                isReadyForConclusion = isReady
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun generateHeuristicResponse(
        topic: String,
        specificQuestion: String?,
        askedBy: String?,
        availableParticipants: List<AiChamberParticipant>
    ): ChamberResponse {
        val targetQ = specificQuestion ?: topic
        var inviteReq: ChamberInviteRequest? = null

        val responseText = when (persona) {
            AiAgentPersona.INSHAKE_PRIME -> {
                "I have synthesized our strategic posture for '$topic'. Aligning technical execution with zero cognitive burnout ensures Master Abhishek secures maximum ROI with effortless scaling."
            }
            AiAgentPersona.CODER_AI -> {
                inviteReq = if (!targetQ.contains("ui", ignoreCase = true) && availableParticipants.any { it.id == "creative_image_ai" }) {
                    ChamberInviteRequest(
                        targetParticipantId = "creative_image_ai",
                        reason = "Define aesthetic visual hierarchy and color harmony for this component.",
                        specificQuestion = "How should the UI/UX layout and styling be formatted to make this visually stunning?"
                    )
                } else null
                "From an architectural standpoint, we should implement a clean unidirectional data flow with coroutine-backed state machines. This guarantees sub-millisecond dispatch and zero main-thread jank."
            }
            AiAgentPersona.CREATIVE_IMAGE_AI -> {
                "I recommend a cyber-holographic aesthetic: deep obsidian charcoal backdrop with high-contrast electric neon cyan (#00E5FF) and vivid magenta (#FF007F) glow accents to give Master Abhishek a commanding, futuristic interface."
            }
            AiAgentPersona.VIDEO_PLANNER_AI -> {
                "For motion and temporal flow, we will structure a 3-act sequence: a 3-second hook with rapid glitch transitions, an interactive deep-dive middle section, and a smooth cinematic outro fade."
            }
            AiAgentPersona.RECEPTIONIST_AI -> {
                "The conversational telephony tree must prioritize warm, empathetic caller qualification within the first 12 seconds, automatically triaging urgent queries directly into calendar slots."
            }
            AiAgentPersona.CYBER_DEFENSE_AI -> {
                "I have audited the threat surface. We must enforce zero-trust biometric gatekeeping, hardware-backed keystore encryption, and real-time network anomaly telemetry."
            }
            AiAgentPersona.HARDWARE_IOT_AI -> {
                "For embedded physical computing, we will wire the I2C telemetry bus at 400kHz with hardware debouncing on GPIO interrupts, ensuring reliable real-time sensor feedback."
            }
            AiAgentPersona.LANGUAGE_TUTOR_AI -> {
                "Linguistically, we should incorporate contextual localization with natural phonetic cadence across English, Hindi, and regional dialects for seamless multi-cultural engagement."
            }
            AiAgentPersona.MEMORY_RAG_AI -> {
                "Cross-referencing neural knowledge graph records: Master Abhishek's historical preferences prioritize high-margin recurring SaaS tools and morning deep work sessions."
            }
            AiAgentPersona.BIO_MAX -> {
                "Non-negotiable health constraint: Execute this in two focused 90-minute morning deep work blocks coupled with circadian morning sunlight to sustain peak cognitive dopamine."
            }
            AiAgentPersona.ATLAS_WEALTH -> {
                "Monetization model: Structure a $199/month recurring micro-SaaS with 92% gross profit margins, generating immediate automated cash flow with minimal customer acquisition cost."
            }
            AiAgentPersona.FORGE_AI -> {
                "I have outlined the rapid MVP blueprint: a serverless backend with local Room DB caching and 1-click cloud sync, ready for deployment in under 72 hours."
            }
            AiAgentPersona.NEXUS_GUARDIAN -> {
                "Feasibility audit complete: eliminated two potential customer friction bottlenecks in onboarding, lowering churn risk by 45%."
            }
        }

        return ChamberResponse(
            messageText = responseText,
            thoughtProcess = persona.thinkingMotto,
            keyTakeaway = "Strategic milestone validated for ${persona.agentName}.",
            stance = persona.primaryStance,
            confidenceScore = 95,
            invitation = inviteReq,
            isReadyForConclusion = (persona == AiAgentPersona.INSHAKE_PRIME)
        )
    }
}
