package com.example.system.max.voice

import android.content.Context
import android.content.SharedPreferences
import com.example.system.max.persona.MaxPersonaDefinition
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Persona Types available for MAX Spoken Voice.
 */
enum class MaxSpokenPersona(val title: String, val description: String, val defaultRate: Float, val defaultPitch: Float) {
    EXECUTIVE("Executive Assistant", "Formal, respectful Hindi & English with clear pronunciation.", 1.0f, 1.0f),
    CASUAL("Casual Companion", "Friendly, natural Hinglish cadence.", 1.08f, 1.05f),
    CYBER_AI("Cyber Core", "Fast, crisp, tactical precision.", 1.15f, 0.95f)
}

/**
 * Manages Spoken Voice Configuration & Settings persistence.
 */
class MaxVoicePersonaSettings private constructor(context: Context) {

    companion object {
        private const val PREFS_NAME = "max_voice_persona_settings"
        private const val KEY_PERSONA = "active_persona"
        private const val KEY_SPEECH_RATE = "speech_rate"
        private const val KEY_PITCH = "speech_pitch"
        private const val KEY_GENDER_SUFFIX = "gender_suffix"
        private const val KEY_AUTO_LANGUAGE_SWITCH = "auto_lang_switch"
        private const val KEY_BARGE_IN_ENABLED = "barge_in_enabled"

        @Volatile private var instance: MaxVoicePersonaSettings? = null

        fun getInstance(context: Context): MaxVoicePersonaSettings {
            return instance ?: synchronized(this) {
                instance ?: MaxVoicePersonaSettings(context.applicationContext).also { instance = it }
            }
        }
    }

    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _activePersona = MutableStateFlow(
        MaxSpokenPersona.valueOf(prefs.getString(KEY_PERSONA, MaxSpokenPersona.EXECUTIVE.name) ?: MaxSpokenPersona.EXECUTIVE.name)
    )
    val activePersona: StateFlow<MaxSpokenPersona> = _activePersona.asStateFlow()

    private val _speechRate = MutableStateFlow(prefs.getFloat(KEY_SPEECH_RATE, 1.02f))
    val speechRate: StateFlow<Float> = _speechRate.asStateFlow()

    private val _pitch = MutableStateFlow(prefs.getFloat(KEY_PITCH, 1.0f))
    val pitch: StateFlow<Float> = _pitch.asStateFlow()

    private val _autoLanguageSwitch = MutableStateFlow(prefs.getBoolean(KEY_AUTO_LANGUAGE_SWITCH, true))
    val autoLanguageSwitch: StateFlow<Boolean> = _autoLanguageSwitch.asStateFlow()

    private val _bargeInEnabled = MutableStateFlow(prefs.getBoolean(KEY_BARGE_IN_ENABLED, true))
    val bargeInEnabled: StateFlow<Boolean> = _bargeInEnabled.asStateFlow()

    fun setPersona(persona: MaxSpokenPersona) {
        _activePersona.value = persona
        _speechRate.value = persona.defaultRate
        _pitch.value = persona.defaultPitch
        prefs.edit()
            .putString(KEY_PERSONA, persona.name)
            .putFloat(KEY_SPEECH_RATE, persona.defaultRate)
            .putFloat(KEY_PITCH, persona.defaultPitch)
            .apply()
    }

    fun setSpeechRate(rate: Float) {
        val clamped = rate.coerceIn(0.6f, 1.8f)
        _speechRate.value = clamped
        prefs.edit().putFloat(KEY_SPEECH_RATE, clamped).apply()
    }

    fun setPitch(pitch: Float) {
        val clamped = pitch.coerceIn(0.7f, 1.5f)
        _pitch.value = clamped
        prefs.edit().putFloat(KEY_PITCH, clamped).apply()
    }

    fun setAutoLanguageSwitch(enabled: Boolean) {
        _autoLanguageSwitch.value = enabled
        prefs.edit().putBoolean(KEY_AUTO_LANGUAGE_SWITCH, enabled).apply()
    }

    fun setBargeInEnabled(enabled: Boolean) {
        _bargeInEnabled.value = enabled
        prefs.edit().putBoolean(KEY_BARGE_IN_ENABLED, enabled).apply()
    }
}
