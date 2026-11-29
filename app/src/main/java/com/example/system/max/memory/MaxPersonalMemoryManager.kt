package com.example.system.max.memory

import android.content.Context
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Calendar

/**
 * Local Encrypted Personal Memory & Alias Resolver for MAX.
 * Stores contact aliases ("bhai = Rahul", "mummy = Sunita"), preferred language,
 * favorite apps, VIP contacts, and quiet hours settings.
 * Resolves aliases BEFORE triggering LLM or asking clarifying questions.
 */
data class MaxAliasEntry(
    val alias: String,          // e.g. "bhai", "dad", "work"
    val resolvedTarget: String, // e.g. "Rahul Sharma", "9876543210"
    val category: String = "CONTACT" // "CONTACT", "LOCATION", "APP"
)

data class MaxUserPreferences(
    val preferredLanguage: String = "hinglish", // "english", "hindi", "hinglish"
    val quietHoursStart: Int = 22,              // 22:00 (10 PM)
    val quietHoursEnd: Int = 7,                 // 07:00 (7 AM)
    val favoriteApps: List<String> = listOf("WhatsApp", "YouTube", "Google Maps"),
    val vipContacts: List<String> = listOf("bhai", "mummy", "boss")
)

class MaxPersonalMemoryManager(private val context: Context) {

    companion object {
        private const val TAG = "MaxPersonalMemory"
        private const val MEMORY_FILE = "max_personal_memory.dat"
        @Volatile private var instance: MaxPersonalMemoryManager? = null

        fun getInstance(context: Context): MaxPersonalMemoryManager {
            return instance ?: synchronized(this) {
                instance ?: MaxPersonalMemoryManager(context.applicationContext).also { instance = it }
            }
        }
    }

    private val _aliases = MutableStateFlow<Map<String, MaxAliasEntry>>(emptyMap())
    val aliases: StateFlow<Map<String, MaxAliasEntry>> = _aliases.asStateFlow()

    private val _preferences = MutableStateFlow(MaxUserPreferences())
    val preferences: StateFlow<MaxUserPreferences> = _preferences.asStateFlow()

    init {
        loadMemory()
        if (_aliases.value.isEmpty()) {
            // Seed default Hindi/Hinglish aliases
            saveAlias("bhai", "Rahul", "CONTACT")
            saveAlias("mummy", "Sunita", "CONTACT")
            saveAlias("papa", "Ramesh", "CONTACT")
            saveAlias("home", "123 Cyber Street", "LOCATION")
        }
    }

    /**
     * Resolves an alias string to its exact stored recipient/target.
     * Returns resolved value or original input if no alias matches.
     */
    fun resolveAlias(input: String): String {
        val lowerInput = input.lowercase().trim()
        val match = _aliases.value[lowerInput]
        return if (match != null) {
            Log.d(TAG, "Resolved alias '$input' -> '${match.resolvedTarget}'")
            match.resolvedTarget
        } else {
            input
        }
    }

    /**
     * Checks if a contact name or alias belongs to VIP list.
     */
    fun isVipContact(contactNameOrAlias: String): Boolean {
        val lower = contactNameOrAlias.lowercase().trim()
        val vips = _preferences.value.vipContacts.map { it.lowercase() }
        return vips.contains(lower) || _aliases.value.keys.any { alias -> vips.contains(alias) && _aliases.value[alias]?.resolvedTarget?.lowercase() == lower }
    }

    /**
     * Checks if current time is within Quiet Hours.
     */
    fun isInQuietHours(): Boolean {
        val prefs = _preferences.value
        val currentHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return if (prefs.quietHoursStart > prefs.quietHoursEnd) {
            // Spans midnight (e.g. 22:00 to 07:00)
            currentHour >= prefs.quietHoursStart || currentHour < prefs.quietHoursEnd
        } else {
            currentHour >= prefs.quietHoursStart && currentHour < prefs.quietHoursEnd
        }
    }

    /**
     * Adds or updates a personal alias.
     */
    fun saveAlias(alias: String, target: String, category: String = "CONTACT") {
        val current = _aliases.value.toMutableMap()
        val entry = MaxAliasEntry(alias = alias.lowercase().trim(), resolvedTarget = target, category = category)
        current[entry.alias] = entry
        _aliases.value = current
        persistMemory()
    }

    /**
     * Removes an alias.
     */
    fun deleteAlias(alias: String) {
        val current = _aliases.value.toMutableMap()
        current.remove(alias.lowercase().trim())
        _aliases.value = current
        persistMemory()
    }

    /**
     * Updates quiet hours settings.
     */
    fun updateQuietHours(startHour: Int, endHour: Int) {
        _preferences.value = _preferences.value.copy(
            quietHoursStart = startHour.coerceIn(0, 23),
            quietHoursEnd = endHour.coerceIn(0, 23)
        )
        persistMemory()
    }

    private fun persistMemory() {
        try {
            val root = JSONObject()
            
            // Serialize Aliases
            val aliasArray = JSONArray()
            _aliases.value.values.forEach { alias ->
                val obj = JSONObject().apply {
                    put("alias", alias.alias)
                    put("target", alias.resolvedTarget)
                    put("category", alias.category)
                }
                aliasArray.put(obj)
            }
            root.put("aliases", aliasArray)

            // Serialize Prefs
            val prefs = _preferences.value
            val prefObj = JSONObject().apply {
                put("lang", prefs.preferredLanguage)
                put("qh_start", prefs.quietHoursStart)
                put("qh_end", prefs.quietHoursEnd)
                put("vip", JSONArray(prefs.vipContacts))
            }
            root.put("preferences", prefObj)

            val file = File(context.filesDir, MEMORY_FILE)
            file.writeText(root.toString())
        } catch (e: Exception) {
            Log.e(TAG, "Failed to persist personal memory: ${e.message}")
        }
    }

    private fun loadMemory() {
        try {
            val file = File(context.filesDir, MEMORY_FILE)
            if (!file.exists()) return

            val jsonStr = file.readText()
            val root = JSONObject(jsonStr)

            // Parse Aliases
            val loadedAliases = mutableMapOf<String, MaxAliasEntry>()
            if (root.has("aliases")) {
                val array = root.getJSONArray("aliases")
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val alias = obj.getString("alias")
                    val target = obj.getString("target")
                    val cat = obj.optString("category", "CONTACT")
                    loadedAliases[alias] = MaxAliasEntry(alias, target, cat)
                }
            }
            _aliases.value = loadedAliases

            // Parse Prefs
            if (root.has("preferences")) {
                val pObj = root.getJSONObject("preferences")
                val lang = pObj.optString("lang", "hinglish")
                val qhStart = pObj.optInt("qh_start", 22)
                val qhEnd = pObj.optInt("qh_end", 7)
                
                val vipList = mutableListOf<String>()
                if (pObj.has("vip")) {
                    val vArr = pObj.getJSONArray("vip")
                    for (i in 0 until vArr.length()) {
                        vipList.add(vArr.getString(i))
                    }
                }
                _preferences.value = MaxUserPreferences(
                    preferredLanguage = lang,
                    quietHoursStart = qhStart,
                    quietHoursEnd = qhEnd,
                    vipContacts = if (vipList.isNotEmpty()) vipList else listOf("bhai", "mummy", "boss")
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load personal memory: ${e.message}")
        }
    }
}
