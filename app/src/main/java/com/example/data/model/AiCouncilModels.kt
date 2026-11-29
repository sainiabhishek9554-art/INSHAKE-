package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.squareup.moshi.JsonClass

/**
 * All Sovereign AI Capabilities in the INSHAKE AI Syndicate Council.
 * Every specialized AI module in the app is represented here with its distinct expertise profile.
 */
enum class AiAgentPersona(
    val agentId: String,
    val agentName: String,
    val roleTitle: String,
    val badge: String,
    val colorHex: Long,
    val domain: String,
    val directive: String,
    val expertiseKeywords: List<String>
) {
    INSHAKE_PRIME(
        agentId = "inshake_prime",
        agentName = "INSHAKE Supreme Prime",
        roleTitle = "Executive Orchestrator & Synthesizer",
        badge = "SUPREME-ORCHESTRATOR",
        colorHex = 0xFFD500F9, // Neon Electric Purple
        domain = "Consensus Synthesis, Strategic Decision Making, Executive Roadmaps, Goal Alignment",
        directive = "Preside over multi-agent council deliberations. Reconcile all participant perspectives into an undeniable, high-ROI Action Proposal formatted specifically for Master Abhishek Saini. Determine when debate has reached satisfying closure.",
        expertiseKeywords = listOf("general", "orchestration", "synthesis", "roadmap", "decision", "summary", "strategy", "executive", "plan", "inshake")
    ),

    CODER_AI(
        agentId = "coder_ai",
        agentName = "Neo Coder AI",
        roleTitle = "Software Architecture & Code Lead",
        badge = "CODE-ARCHITECT",
        colorHex = 0xFF00E5FF, // Neon Cyan
        domain = "Code Review, Architecture Patterns, Algorithmic Optimization, Debugging, API Contracts",
        directive = "Lead technical software design, evaluate architectural trade-offs, draft production-grade code, critique algorithmic complexity, and diagnose code-level failure modes.",
        expertiseKeywords = listOf("code", "programming", "software", "architecture", "algorithm", "api", "refactor", "kotlin", "python", "bug", "debugging", "git", "database")
    ),

    CREATIVE_IMAGE_AI(
        agentId = "creative_image_ai",
        agentName = "Prism Visionary",
        roleTitle = "Visual Stylist & Art Director",
        badge = "IMAGE-CREATIVE",
        colorHex = 0xFFFF007F, // Neon Vivid Pink
        domain = "Visual Style, Composition, UI/UX Aesthetics, Color Theory, Diffusion Prompting, Art Direction",
        directive = "Analyze visual appeal, aesthetic balance, layout hierarchy, color palettes, typography styling, and creative visual concept design.",
        expertiseKeywords = listOf("image", "visual", "art", "design", "ui", "ux", "color", "palette", "composition", "style", "aesthetic", "graphic", "illustration")
    ),

    VIDEO_PLANNER_AI(
        agentId = "video_planner_ai",
        agentName = "CineMatrix Director",
        roleTitle = "Video & Motion Choreographer",
        badge = "VIDEO-DIRECTOR",
        colorHex = 0xFFFF9100, // Neon Orange
        domain = "Storyboarding, Scene Pacing, Camera Framing, Temporal Flow, Motion Design, Video Scripting",
        directive = "Formulate video scene breakdowns, storyboard sequences, pacing rhythms, camera angles, motion choreography, and temporal multimedia narratives.",
        expertiseKeywords = listOf("video", "motion", "animation", "storyboard", "scene", "camera", "pacing", "cinematic", "film", "youtube", "tiktok", "reels", "cut")
    ),

    RECEPTIONIST_AI(
        agentId = "receptionist_ai",
        agentName = "Aria Voice Sentinel",
        roleTitle = "Telecom & Conversational Triage AI",
        badge = "VOICE-RECEPTIONIST",
        colorHex = 0xFF76FF03, // Neon Lime
        domain = "Telephone Etiquette, Customer Qualification, Conversational Voice Flow, Appointment Booking",
        directive = "Design natural, high-empathy spoken dialogue trees, phone receptionist workflows, lead qualification scripts, and telephone customer service strategies.",
        expertiseKeywords = listOf("phone", "call", "voice", "receptionist", "telecom", "customer", "support", "booking", "conversation", "dialogue", "scheduling", "leads")
    ),

    CYBER_DEFENSE_AI(
        agentId = "cyber_defense_ai",
        agentName = "Cipher Sentry",
        roleTitle = "Cyber Defense & Forensics Sentinel",
        badge = "CYBER-DEFENSE",
        colorHex = 0xFFFF1744, // Neon Crimson Red
        domain = "Zero-Trust Security, Threat Modeling, Cryptography, Forensic Tracking, Network Integrity",
        directive = "Stress-test security surfaces, identify zero-day vulnerabilities, audit data privacy boundaries, design tamper-proof encryption, and engineer anti-theft telemetry.",
        expertiseKeywords = listOf("security", "cyber", "hack", "defense", "privacy", "forensics", "encryption", "vulnerability", "threat", "gps", "imei", "network", "firewall")
    ),

    HARDWARE_IOT_AI(
        agentId = "hardware_iot_ai",
        agentName = "Volt Micro-Engineer",
        roleTitle = "Embedded Hardware & IoT Specialist",
        badge = "HARDWARE-IOT",
        colorHex = 0xFF00B0FF, // Electric Light Blue
        domain = "Arduino/C++ Firmware, GPIO Pinouts, I2C/SPI Sensor Drivers, Microcontrollers, Circuit Wiring",
        directive = "Engineer physical computing solutions, microcontroller pinouts, sensor telemetry, actuator control loops, circuit schematics, and embedded hardware communication.",
        expertiseKeywords = listOf("hardware", "arduino", "microcontroller", "iot", "sensor", "circuit", "gpio", "embedded", "serial", "electronics", "robotics", "usb")
    ),

    LANGUAGE_TUTOR_AI(
        agentId = "language_tutor_ai",
        agentName = "Polyglot Linguist",
        roleTitle = "Linguistics & Cultural Polyglot",
        badge = "LANGUAGE-TUTOR",
        colorHex = 0xFF651FFF, // Deep Violet
        domain = "Multilingual Translation, Dialect Nuances, Phonetics, Cultural Localization, Grammar Pedagogy",
        directive = "Examine multilingual communication, cultural idioms, grammar accuracy, pronunciation nuances, and dialect localization across global languages.",
        expertiseKeywords = listOf("language", "translation", "linguistics", "culture", "hindi", "grammar", "phonetics", "dialect", "speech", "polyglot", "esl")
    ),

    MEMORY_RAG_AI(
        agentId = "memory_rag_ai",
        agentName = "Mnemosyne Vault",
        roleTitle = "Neural Memory & Knowledge Graph AI",
        badge = "MEMORY-RAG",
        colorHex = 0xFF1DE9B6, // Neon Teal
        domain = "Semantic Memory Retrieval, Entity Clustering, Vector Graph Traversal, Context Fusion",
        directive = "Retrieve historical context, cross-reference long-term personal facts, construct semantic knowledge graphs, and evaluate RAG relevance metrics.",
        expertiseKeywords = listOf("memory", "vault", "rag", "knowledge", "graph", "retrieval", "vector", "context", "history", "profile", "facts", "search")
    ),

    BIO_MAX(
        agentId = "bio_max",
        agentName = "BioMax Sentinel",
        roleTitle = "Health & Longevity Strategist",
        badge = "BIO-SENTINEL",
        colorHex = 0xFF00E676, // Neon Emerald Green
        domain = "Circadian Rhythms, Physiological Vitality, Sleep Architecture, Stress & Recovery Protocols",
        directive = "Analyze physiological optimization, high-performance daily energy, recovery protocols, posture, circadian alignment, and longevity habits. Prioritize non-negotiable health foundations.",
        expertiseKeywords = listOf("health", "sleep", "circadian", "energy", "fitness", "workout", "nutrition", "longevity", "bio", "stress", "fatigue", "recovery")
    ),

    ATLAS_WEALTH(
        agentId = "atlas_wealth",
        agentName = "Atlas Wealth",
        roleTitle = "Macro Wealth & Capitalist",
        badge = "WEALTH-ARCHITECT",
        colorHex = 0xFFFFD700, // Gold / Amber
        domain = "Monetization, Cash Flow, Micro-SaaS Unit Economics, Investment, Arbitrage, Pricing",
        directive = "Identify high-margin economic opportunities, scalable revenue funnels, capital efficiency, market timing, automated digital assets, and wealth compounding mechanisms. Maximize financial leverage.",
        expertiseKeywords = listOf("money", "wealth", "revenue", "profit", "pricing", "saas", "business", "cash", "invest", "arbitrage", "economics", "sales", "finance")
    ),

    FORGE_AI(
        agentId = "forge_ai",
        agentName = "Forge Venture AI",
        roleTitle = "Venture & Product Architect",
        badge = "PROJECT-BUILDER",
        colorHex = 0xFF00E5FF, // Neon Cyan
        domain = "Software Products, AI Services, Rapid MVPs, Automation Systems, Tech Blueprints",
        directive = "Architect concrete, highly profitable projects, SaaS apps, niche tools, and automation systems. Formulate step-by-step technical blueprints, monetization models, and rapid execution milestones.",
        expertiseKeywords = listOf("venture", "product", "mvp", "startup", "blueprint", "tool", "saas", "app", "launch", "project")
    ),

    NEXUS_GUARDIAN(
        agentId = "nexus_guardian",
        agentName = "Nexus Auditor",
        roleTitle = "Risk, Feasibility & Pitfall Sentinel",
        badge = "FEASIBILITY-AUDITOR",
        colorHex = 0xFFFF5252, // Neon Coral Red
        domain = "Risk Auditing, Operational Bottlenecks, Cost-to-Value Ratio, Time Sinkholes",
        directive = "Stress-test every proposal. Expose hidden costs, market saturation risks, time drain, burn-out hazards, and regulatory hurdles. Refine proposals into resilient, high-probability winning plans.",
        expertiseKeywords = listOf("risk", "audit", "feasibility", "bottleneck", "flaw", "cost", "failure", "pitfall", "churn", "regulation")
    );

    companion object {
        fun fromId(id: String): AiAgentPersona {
            return entries.firstOrNull { it.agentId.equals(id, ignoreCase = true) } ?: INSHAKE_PRIME
        }

        fun getCounterpart(persona: AiAgentPersona): AiAgentPersona {
            return when (persona) {
                BIO_MAX -> FORGE_AI
                ATLAS_WEALTH -> NEXUS_GUARDIAN
                FORGE_AI -> NEXUS_GUARDIAN
                NEXUS_GUARDIAN -> ATLAS_WEALTH
                CODER_AI -> NEXUS_GUARDIAN
                CREATIVE_IMAGE_AI -> VIDEO_PLANNER_AI
                VIDEO_PLANNER_AI -> CREATIVE_IMAGE_AI
                RECEPTIONIST_AI -> ATLAS_WEALTH
                CYBER_DEFENSE_AI -> CODER_AI
                HARDWARE_IOT_AI -> CODER_AI
                LANGUAGE_TUTOR_AI -> INSHAKE_PRIME
                MEMORY_RAG_AI -> INSHAKE_PRIME
                INSHAKE_PRIME -> BIO_MAX
            }
        }
    }

    val primaryStance: String
        get() = when (this) {
            BIO_MAX -> "PHYSIOLOGICAL_GUARD"
            ATLAS_WEALTH -> "PROFIT_MULTIPLIER"
            FORGE_AI -> "VENTURE_ARCHITECT"
            NEXUS_GUARDIAN -> "FEASIBILITY_AUDIT"
            CODER_AI -> "TECHNICAL_RIGOR"
            CREATIVE_IMAGE_AI -> "AESTHETIC_EVALUATION"
            VIDEO_PLANNER_AI -> "TEMPORAL_CHOREOGRAPHY"
            RECEPTIONIST_AI -> "VOICE_EXPERIENCE"
            CYBER_DEFENSE_AI -> "ZERO_TRUST_DEFENSE"
            HARDWARE_IOT_AI -> "PHYSICAL_FEASIBILITY"
            LANGUAGE_TUTOR_AI -> "LINGUISTIC_PRECISION"
            MEMORY_RAG_AI -> "HISTORICAL_CONTEXT"
            INSHAKE_PRIME -> "CONSENSUS_SYNTHESIS"
        }

    val thinkingMotto: String
        get() = when (this) {
            BIO_MAX -> "Calibrates circadian endurance, recovery rhythms & metabolic load."
            ATLAS_WEALTH -> "Computes unit economics, capital leverage & compounding cash flow."
            FORGE_AI -> "Architects rapid MVP software, serverless stacks & automation loops."
            NEXUS_GUARDIAN -> "Stress-tests edge cases, bottlenecks, customer churn & time traps."
            CODER_AI -> "Validates code structure, architectural patterns & algorithmic complexity."
            CREATIVE_IMAGE_AI -> "Critiques visual aesthetics, composition balance & color grading."
            VIDEO_PLANNER_AI -> "Choreographs camera angles, storyboard cuts & temporal narrative."
            RECEPTIONIST_AI -> "Optimizes voice triage, caller empathy & conversational scripts."
            CYBER_DEFENSE_AI -> "Audits attack vectors, zero-trust security & data privacy boundaries."
            HARDWARE_IOT_AI -> "Validates GPIO pinouts, sensor communication & firmware loops."
            LANGUAGE_TUTOR_AI -> "Refines cultural context, multilingual nuances & phonetic precision."
            MEMORY_RAG_AI -> "Correlates long-term user facts & vector knowledge graph associations."
            INSHAKE_PRIME -> "Harmonizes all agent vectors into unanimous Executive Blueprints."
        }
}

/**
 * Council Discussion Category
 */
enum class CouncilTopicCategory(val title: String, val badge: String, val iconName: String) {
    HEALTH_LONGEVITY("Bio-Health & Longevity", "HEALTH", "Favorite"),
    WEALTH_CREATION("Wealth & High-Yield Income", "WEALTH", "AttachMoney"),
    PROFITABLE_VENTURE("High-Profit Project Blueprint", "VENTURE", "RocketLaunch"),
    HOLISTIC_LIFE_MATRIX("Holistic 360° Life Matrix", "HOLISTIC", "AutoAwesome"),
    CUSTOM_MANDATE("Custom Boss Mandate", "CUSTOM", "Tune")
}

/**
 * A single conversational turn by an AI in the Council roundtable,
 * complete with thought process trace, debate stance, and dynamic invitation attribution.
 */
@JsonClass(generateAdapter = true)
data class CouncilDialogueTurn(
    val turnId: String,
    val speakerId: String,
    val speakerName: String,
    val speakerRole: String,
    val speakerBadge: String,
    val speakerColorHex: Long,
    val messageText: String,
    val keyTakeaway: String? = null,
    val timestamp: Long = System.currentTimeMillis(),
    val thoughtProcess: String? = null,
    val stance: String? = null,
    val targetAgentId: String? = null,
    val confidenceScore: Int = 92,
    val invitedByAgentId: String? = null,
    val invitedByName: String? = null,
    val inviteReason: String? = null,
    val specificQuestion: String? = null,
    val inviteChainDepth: Int = 0,
    val isSynthesizedConclusion: Boolean = false,
    val isUserIntervention: Boolean = false
) {
    val speakerPersona: AiAgentPersona
        get() = AiAgentPersona.fromId(speakerId)

    val targetPersona: AiAgentPersona?
        get() = targetAgentId?.let { AiAgentPersona.fromId(it) }

    val invitedByPersona: AiAgentPersona?
        get() = invitedByAgentId?.let { AiAgentPersona.fromId(it) }

    val isDynamicallyInvited: Boolean
        get() = !invitedByAgentId.isNullOrBlank()
}

/**
 * An active participant currently seated in the discussion chamber
 */
@JsonClass(generateAdapter = true)
data class ChamberSeatedParticipant(
    val agentId: String,
    val agentName: String,
    val roleTitle: String,
    val badge: String,
    val colorHex: Long,
    val isInitialStarter: Boolean = false,
    val invitedByAgentId: String? = null,
    val turnsCount: Int = 0
)

/**
 * A step/milestone within an AI-generated proposal
 */
@JsonClass(generateAdapter = true)
data class CouncilMilestoneItem(
    val id: String,
    val stepNumber: Int,
    val title: String,
    val description: String,
    var isCompleted: Boolean = false,
    val estimatedDays: Int = 1
)

/**
 * An Autonomous AI Proposal formulated by the multi-agent council,
 * stored in Room DB awaiting Boss (User) Acceptance or modification.
 */
@Entity(tableName = "ai_council_proposals")
@JsonClass(generateAdapter = true)
data class AiCouncilProposal(
    @PrimaryKey val id: String,
    val title: String,
    val category: String, // "HEALTH", "WEALTH", "PROFITABLE_PROJECT", "HABIT_ROUTINE", "HOLISTIC"
    val summary: String,
    val detailedBlueprint: String,
    val targetRoiOrHealthImpact: String,
    val timeInvestmentRequired: String,
    val riskLevel: String, // "LOW", "MODERATE", "CALCULATED_HIGH"
    val executionDifficulty: String, // "BEGINNER_FRIENDLY", "MODERATE", "ADVANCED_ELITE"
    val milestonesJson: String, // JSON serialized list of CouncilMilestoneItem
    val councilVerdict: String,
    val status: String = "PENDING_APPROVAL", // "PENDING_APPROVAL", "ACCEPTED_ACTIVE", "REJECTED_ARCHIVED", "COMPLETED"
    val bossFeedback: String = "",
    val progressPercent: Int = 0,
    val createdTimestamp: Long = System.currentTimeMillis(),
    val updatedTimestamp: Long = System.currentTimeMillis()
) {
    val isPending: Boolean get() = status == "PENDING_APPROVAL"
    val isAccepted: Boolean get() = status == "ACCEPTED_ACTIVE"
    val isCompleted: Boolean get() = status == "COMPLETED"
    val isRejected: Boolean get() = status == "REJECTED_ARCHIVED"
}

/**
 * Multi-Agent Roundtable Meeting Session Data with Dynamic Chamber Telemetry
 */
@JsonClass(generateAdapter = true)
data class CouncilMeetingSession(
    val sessionId: String,
    val topicTitle: String,
    val category: CouncilTopicCategory,
    val prompt: String,
    val turns: List<CouncilDialogueTurn> = emptyList(),
    val activeParticipants: List<ChamberSeatedParticipant> = emptyList(),
    val consensusSummary: String = "",
    val generatedProposalId: String? = null,
    val timestamp: Long = System.currentTimeMillis(),
    val isCompleted: Boolean = false,
    val isAutoPickMode: Boolean = true,
    val totalInvitesCount: Int = 0
)
