package com.example.system.max.telecom

import com.example.system.max.persona.MaxPersonaDefinition

/**
 * Strict System Prompts for Call Receptionist Mode.
 * Driven by the central unified MaxPersonaDefinition.
 */
object MaxReceptionistPrompts {

    val RECEPTIONIST_SYSTEM_PROMPT: String
        get() = MaxPersonaDefinition.buildSystemPromptHeader(
            subFeature = MaxPersonaDefinition.SubFeatureType.CALL_RECEPTIONIST
        )

    const val BOSS_SUMMARY_PROMPT = """
Summarize what the caller said for Boss in exactly ONE short Hinglish sentence.
Example: "Boss, Rahul keh rahe hain ki kal ki meeting ke baare me baat karni hai."
"""
}

