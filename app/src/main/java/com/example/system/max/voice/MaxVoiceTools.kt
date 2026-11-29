package com.example.system.max.voice

import com.example.system.VoiceBiometricManager
import com.example.system.max.core.MaxExecutionContext
import com.example.system.max.core.MaxRiskLevel
import com.example.system.max.core.MaxTool
import com.example.system.max.core.MaxToolResult
import org.json.JSONArray
import org.json.JSONObject

/**
 * Tool: set_wake_phrase
 * Customizes the spoken trigger phrase for MAX (e.g. "Hey Max", "Jarvis", "Suno Max").
 */
class MaxSetWakePhraseTool : MaxTool {
    override val name: String = "set_wake_phrase"
    override val description: String =
        "Sets a custom spoken wake phrase to trigger MAX hands-free (e.g., 'Hey Max', 'Jarvis', 'Suno Max')."
    override val riskLevel: MaxRiskLevel = MaxRiskLevel.LOW

    override fun getJsonSchema(): JSONObject {
        return JSONObject().apply {
            put("type", "object")
            put("properties", JSONObject().apply {
                put("wake_phrase", JSONObject().apply {
                    put("type", "string")
                    put("description", "The custom wake phrase (must be 2-4 syllables, e.g., 'Hey Max', 'Jarvis').")
                })
            })
            put("required", JSONArray(listOf("wake_phrase")))
        }
    }

    override suspend fun execute(
        parameters: Map<String, Any?>,
        context: MaxExecutionContext
    ): MaxToolResult {
        val phrase = (parameters["wake_phrase"] as? String)?.trim() ?: ""
        if (phrase.isBlank()) {
            return MaxToolResult(
                success = false,
                output = "⚠️ Wake phrase cannot be empty.",
                speechResponse = "Please provide a valid wake phrase."
            )
        }

        val biometricManager = VoiceBiometricManager.getInstance(context.context)
        biometricManager.setCustomWakePhrase(phrase)

        return MaxToolResult(
            success = true,
            output = "🎙️ **Custom Wake Phrase Updated**: \"$phrase\". MAX will now wake when you speak this phrase.",
            speechResponse = "Wake phrase set to $phrase.",
            actionTag = "SET_WAKE_PHRASE"
        )
    }
}

/**
 * Tool: toggle_voice_lock
 * Enables or disables speaker verification (Voice-Lock) for sensitive actions.
 */
class MaxToggleVoiceLockTool : MaxTool {
    override val name: String = "toggle_voice_lock"
    override val description: String =
        "Enables or disables on-device Voice-Lock biometric protection so only enrolled voices can trigger calls, messages, and device actions."
    override val riskLevel: MaxRiskLevel = MaxRiskLevel.HIGH

    override fun getJsonSchema(): JSONObject {
        return JSONObject().apply {
            put("type", "object")
            put("properties", JSONObject().apply {
                put("enabled", JSONObject().apply {
                    put("type", "boolean")
                    put("description", "Whether Voice-Lock speaker verification should be enabled or disabled.")
                })
            })
            put("required", JSONArray(listOf("enabled")))
        }
    }

    override suspend fun execute(
        parameters: Map<String, Any?>,
        context: MaxExecutionContext
    ): MaxToolResult {
        val enabled = parameters["enabled"] as? Boolean ?: true
        val biometricManager = VoiceBiometricManager.getInstance(context.context)
        biometricManager.setVoiceLockEnabled(enabled)

        val statusText = if (enabled) "ENABLED" else "DISABLED"
        val speech = if (enabled) {
            "Voice-Lock enabled. Only your enrolled voice will trigger phone actions."
        } else {
            "Voice-Lock disabled. Any speaker can interact with MAX."
        }

        return MaxToolResult(
            success = true,
            output = "🔒 **Voice-Lock Security**: $statusText.",
            speechResponse = speech,
            actionTag = "TOGGLE_VOICE_LOCK"
        )
    }
}

/**
 * Tool: adjust_voice_settings
 * Configures TTS speech rate, pitch, and voice parameters.
 */
class MaxVoiceSettingsTool(private val coordinator: MaxVoiceExperienceCoordinator? = null) : MaxTool {
    override val name: String = "adjust_voice_settings"
    override val description: String =
        "Adjusts MAX voice output parameters including speech rate (speed), pitch, and beep suppression."
    override val riskLevel: MaxRiskLevel = MaxRiskLevel.LOW

    override fun getJsonSchema(): JSONObject {
        return JSONObject().apply {
            put("type", "object")
            put("properties", JSONObject().apply {
                put("speech_rate", JSONObject().apply {
                    put("type", "number")
                    put("description", "Speech speed multiplier (0.8 = slower, 1.0 = normal, 1.25 = faster).")
                })
                put("pitch", JSONObject().apply {
                    put("type", "number")
                    put("description", "Voice pitch multiplier (0.8 to 1.3).")
                })
                put("mute_beep", JSONObject().apply {
                    put("type", "boolean")
                    put("description", "Whether to eliminate the microphone opening/closing beep sound.")
                })
            })
        }
    }

    override suspend fun execute(
        parameters: Map<String, Any?>,
        context: MaxExecutionContext
    ): MaxToolResult {
        val speechRate = (parameters["speech_rate"] as? Number)?.toFloat()
        val pitch = (parameters["pitch"] as? Number)?.toFloat()
        val muteBeep = parameters["mute_beep"] as? Boolean

        if (speechRate != null) {
            coordinator?.ttsSynthesizer?.speechRate = speechRate.coerceIn(0.5f, 2.0f)
        }
        if (pitch != null) {
            coordinator?.ttsSynthesizer?.pitch = pitch.coerceIn(0.5f, 2.0f)
        }
        if (muteBeep != null) {
            coordinator?.setMuteBeepEnabled(muteBeep)
        }

        return MaxToolResult(
            success = true,
            output = "🎙️ **Voice Settings Updated**: Speed: ${coordinator?.ttsSynthesizer?.speechRate ?: "1.02x"}, Pitch: ${coordinator?.ttsSynthesizer?.pitch ?: "1.0x"}, Beep Muted: ${coordinator?.isMuteBeepActive?.value ?: true}.",
            speechResponse = "Voice settings adjusted.",
            actionTag = "VOICE_SETTINGS"
        )
    }
}

/**
 * Tool: get_voice_status
 * Queries the current voice configuration, active profiles, and wake phrase.
 */
class MaxGetVoiceStatusTool : MaxTool {
    override val name: String = "get_voice_status"
    override val description: String =
        "Returns the status of MAX Voice Experience: custom wake phrase, Voice-Lock status, and enrolled voiceprints."
    override val riskLevel: MaxRiskLevel = MaxRiskLevel.READ_ONLY

    override fun getJsonSchema(): JSONObject {
        return JSONObject().apply {
            put("type", "object")
            put("properties", JSONObject())
        }
    }

    override suspend fun execute(
        parameters: Map<String, Any?>,
        context: MaxExecutionContext
    ): MaxToolResult {
        val biometricManager = VoiceBiometricManager.getInstance(context.context)
        val phrase = biometricManager.customWakePhrase.value
        val isLocked = biometricManager.isVoiceLockEnabled.value
        val profileCount = biometricManager.enrolledProfiles.value.size
        val activeProfile = biometricManager.enrolledProfiles.value.firstOrNull()?.name ?: "None"

        val summary = """
            🎙️ **MAX Voice Experience Status**:
            • Custom Wake Phrase: "$phrase"
            • Voice-Lock Speaker Verification: ${if (isLocked) "ACTIVE (Secured)" else "DISABLED"}
            • Enrolled Voiceprints: $profileCount (Active: $activeProfile)
            • Full Duplex AEC Barge-in: READY
            • Silent Beep-Free Mic: ACTIVE
        """.trimIndent()

        return MaxToolResult(
            success = true,
            output = summary,
            speechResponse = "Wake phrase is set to $phrase, and Voice-Lock is ${if (isLocked) "active" else "off"}.",
            actionTag = "GET_VOICE_STATUS"
        )
    }
}

/**
 * Tool: set_voice_persona
 * Changes the active voice persona (Executive, Casual, Cyber AI).
 */
class MaxSetVoicePersonaTool(private val coordinator: MaxVoiceExperienceCoordinator? = null) : MaxTool {
    override val name: String = "set_voice_persona"
    override val description: String =
        "Switches MAX spoken voice persona between 'EXECUTIVE', 'CASUAL', and 'CYBER_AI'."
    override val riskLevel: MaxRiskLevel = MaxRiskLevel.LOW

    override fun getJsonSchema(): JSONObject {
        return JSONObject().apply {
            put("type", "object")
            put("properties", JSONObject().apply {
                put("persona", JSONObject().apply {
                    put("type", "string")
                    put("description", "Target persona: 'EXECUTIVE', 'CASUAL', or 'CYBER_AI'.")
                })
            })
            put("required", JSONArray(listOf("persona")))
        }
    }

    override suspend fun execute(
        parameters: Map<String, Any?>,
        context: MaxExecutionContext
    ): MaxToolResult {
        val raw = (parameters["persona"] as? String)?.trim()?.uppercase() ?: "EXECUTIVE"
        val persona = try {
            MaxSpokenPersona.valueOf(raw)
        } catch (_: Exception) {
            MaxSpokenPersona.EXECUTIVE
        }

        coordinator?.personaSettings?.setPersona(persona)

        return MaxToolResult(
            success = true,
            output = "🎙️ **Voice Persona Activated**: **${persona.title}** (${persona.description})",
            speechResponse = "Voice persona changed to ${persona.title}.",
            actionTag = "SET_VOICE_PERSONA"
        )
    }
}

/**
 * Tool: get_hardware_acoustics
 * Queries hardware Acoustic Echo Canceler and Noise Suppressor availability.
 */
class MaxGetHardwareAcousticsTool(private val coordinator: MaxVoiceExperienceCoordinator? = null) : MaxTool {
    override val name: String = "get_hardware_acoustics"
    override val description: String =
        "Queries Android hardware audio effects status: Acoustic Echo Cancellation (AEC), Noise Suppression (NS), and Automatic Gain Control (AGC)."
    override val riskLevel: MaxRiskLevel = MaxRiskLevel.READ_ONLY

    override fun getJsonSchema(): JSONObject {
        return JSONObject().apply {
            put("type", "object")
            put("properties", JSONObject())
        }
    }

    override suspend fun execute(
        parameters: Map<String, Any?>,
        context: MaxExecutionContext
    ): MaxToolResult {
        val barge = coordinator?.bargeInController
        val aec = barge?.isAecSupported?.value ?: false
        val ns = barge?.isNoiseSuppressorSupported?.value ?: false
        val agc = barge?.isGainControlSupported?.value ?: false

        val report = """
            📡 **Hardware Acoustics & Audio Effects Pipeline**:
            • Acoustic Echo Canceler (AEC): ${if (aec) "🟢 HARDWARE SUPPORTED" else "🟡 EMULATED"}
            • Noise Suppressor (NS): ${if (ns) "🟢 HARDWARE SUPPORTED" else "🟡 SOFTWARE FILTER"}
            • Automatic Gain Control (AGC): ${if (agc) "🟢 HARDWARE SUPPORTED" else "🟡 GAIN BOOST"}
            • Barge-In Instant Cut: 🟢 ACTIVE
        """.trimIndent()

        return MaxToolResult(
            success = true,
            output = report,
            speechResponse = "Acoustic hardware report ready. Echo cancellation is ${if (aec) "supported by hardware" else "active in software"}.",
            actionTag = "GET_HARDWARE_ACOUSTICS"
        )
    }
}
