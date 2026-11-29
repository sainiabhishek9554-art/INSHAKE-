package com.example.system.max.telecom

import android.content.Context
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Configuration & Settings Model for Call Receptionist Mode.
 */
data class MaxReceptionistConfig(
    val isEnabled: Boolean = true,
    val defaultNoResponseAction: String = "AUTO_ANSWER", // "AUTO_ANSWER", "SILENCE", "REJECT", "LET_RING"
    val contactsOnlyMode: Boolean = false,
    val autoRejectSpam: Boolean = true,
    val quietHoursActive: Boolean = false,
    val maxGender: String = "DUNGA", // "DUNGA" (Male - dunga) or "DUNGI" (Female - dungi)
    val customGreetingText: String = "Namaste, Boss abhi busy hain. Aapko koi kaam ho to bata dijiye, main unhe bata",
    val maxCallExchanges: Int = 4,
    val keepTranscriptsToggle: Boolean = false, // OFF by default for privacy; stores text summaries only
    val vipWhitelistNumbers: Set<String> = setOf()
)

class MaxReceptionistSettings(private val context: Context) {

    companion object {
        private const val TAG = "MaxReceptionistSettings"
        private const val SETTINGS_FILE = "max_receptionist_config.dat"
        @Volatile private var instance: MaxReceptionistSettings? = null

        fun getInstance(context: Context): MaxReceptionistSettings {
            return instance ?: synchronized(this) {
                instance ?: MaxReceptionistSettings(context.applicationContext).also { instance = it }
            }
        }
    }

    private val _config = MutableStateFlow(MaxReceptionistConfig())
    val config: StateFlow<MaxReceptionistConfig> = _config.asStateFlow()

    init {
        loadSettings()
    }

    fun updateConfig(newConfig: MaxReceptionistConfig) {
        _config.value = newConfig
        persistSettings()
        Log.i(TAG, "Updated Receptionist Config: $newConfig")
    }

    fun setEnabled(enabled: Boolean) {
        updateConfig(_config.value.copy(isEnabled = enabled))
    }

    fun addVipNumber(phoneNumber: String) {
        val clean = phoneNumber.trim()
        if (clean.isNotBlank()) {
            val updated = _config.value.vipWhitelistNumbers.toMutableSet().apply { add(clean) }
            updateConfig(_config.value.copy(vipWhitelistNumbers = updated))
        }
    }

    fun removeVipNumber(phoneNumber: String) {
        val clean = phoneNumber.trim()
        val updated = _config.value.vipWhitelistNumbers.toMutableSet().apply { remove(clean) }
        updateConfig(_config.value.copy(vipWhitelistNumbers = updated))
    }

    fun isVipNumber(phoneNumber: String): Boolean {
        if (phoneNumber.isBlank()) return false
        val cleanNumber = phoneNumber.replace(Regex("[^0-9+]"), "")
        return _config.value.vipWhitelistNumbers.any { vip ->
            val cleanVip = vip.replace(Regex("[^0-9+]"), "")
            cleanNumber.endsWith(cleanVip) || cleanVip.endsWith(cleanNumber)
        }
    }

    private fun persistSettings() {
        try {
            val c = _config.value
            val obj = JSONObject().apply {
                put("enabled", c.isEnabled)
                put("defaultAction", c.defaultNoResponseAction)
                put("contactsOnly", c.contactsOnlyMode)
                put("autoRejectSpam", c.autoRejectSpam)
                put("quietHours", c.quietHoursActive)
                put("gender", c.maxGender)
                put("greeting", c.customGreetingText)
                put("maxExchanges", c.maxCallExchanges)
                put("keepTranscripts", c.keepTranscriptsToggle)
                put("vips", JSONArray(c.vipWhitelistNumbers))
            }
            val file = File(context.filesDir, SETTINGS_FILE)
            file.writeText(obj.toString())
        } catch (e: Exception) {
            Log.e(TAG, "Failed to persist receptionist settings: ${e.message}")
        }
    }

    private fun loadSettings() {
        try {
            val file = File(context.filesDir, SETTINGS_FILE)
            if (!file.exists()) return

            val obj = JSONObject(file.readText())
            val vips = mutableSetOf<String>()
            if (obj.has("vips")) {
                val arr = obj.getJSONArray("vips")
                for (i in 0 until arr.length()) {
                    vips.add(arr.getString(i))
                }
            }

            _config.value = MaxReceptionistConfig(
                isEnabled = obj.optBoolean("enabled", true),
                defaultNoResponseAction = obj.optString("defaultAction", "SILENCE"),
                contactsOnlyMode = obj.optBoolean("contactsOnly", false),
                autoRejectSpam = obj.optBoolean("autoRejectSpam", true),
                quietHoursActive = obj.optBoolean("quietHours", false),
                maxGender = obj.optString("gender", "DUNGA"),
                customGreetingText = obj.optString("greeting", "Namaste, Boss abhi busy hain. Aapko koi kaam ho to bata dijiye, main unhe bata"),
                maxCallExchanges = obj.optInt("maxExchanges", 4),
                keepTranscriptsToggle = obj.optBoolean("keepTranscripts", false),
                vipWhitelistNumbers = vips
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load receptionist settings: ${e.message}")
        }
    }
}
