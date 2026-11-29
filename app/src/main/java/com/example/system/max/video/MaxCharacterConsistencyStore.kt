package com.example.system.max.video

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import com.example.system.max.memory.MaxEncryptedMemoryManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * Visual DNA Profile for Character Consistency across multi-scene video projects.
 */
data class CharacterVisualProfile(
    val id: String = UUID.randomUUID().toString().take(8),
    val name: String,
    val role: String = "Protagonist",
    val physicalDescription: String,
    val signatureOutfit: String,
    val hairAndFace: String,
    val artStyle: String = "Cinematic 3D Animated",
    val referenceImageBase64: String? = null,
    val promptAnchor: String,
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * Phase 5 Character Consistency Engine.
 * Generates and stores reference embedding/image metadata per character on first appearance,
 * and reuses it for every subsequent scene and project so characters look identical throughout.
 */
class MaxCharacterConsistencyStore private constructor(private val context: Context) {

    companion object {
        private const val TAG = "MaxCharacterConsistency"
        private const val PREFS_NAME = "max_character_consistency_store"
        private const val KEY_CHARACTERS = "characters_json"

        @Volatile private var instance: MaxCharacterConsistencyStore? = null

        fun getInstance(context: Context): MaxCharacterConsistencyStore {
            return instance ?: synchronized(this) {
                instance ?: MaxCharacterConsistencyStore(context.applicationContext).also { instance = it }
            }
        }
    }

    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _characters = MutableStateFlow<Map<String, CharacterVisualProfile>>(emptyMap())
    val characters: StateFlow<Map<String, CharacterVisualProfile>> = _characters.asStateFlow()

    init {
        loadCharacters()
    }

    private fun loadCharacters() {
        val rawJson = prefs.getString(KEY_CHARACTERS, null) ?: return
        try {
            val arr = JSONArray(rawJson)
            val map = mutableMapOf<String, CharacterVisualProfile>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val profile = CharacterVisualProfile(
                    id = obj.optString("id", UUID.randomUUID().toString()),
                    name = obj.getString("name"),
                    role = obj.optString("role", "Protagonist"),
                    physicalDescription = obj.optString("physicalDescription", ""),
                    signatureOutfit = obj.optString("signatureOutfit", ""),
                    hairAndFace = obj.optString("hairAndFace", ""),
                    artStyle = obj.optString("artStyle", "Cinematic 3D Animated"),
                    referenceImageBase64 = obj.optString("referenceImageBase64", null),
                    promptAnchor = obj.optString("promptAnchor", ""),
                    createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                )
                map[profile.name.lowercase().trim()] = profile
            }
            _characters.value = map
            Log.d(TAG, "Loaded ${map.size} persistent character visual profiles.")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load character profiles: ${e.message}")
        }
    }

    private fun saveCharacters() {
        try {
            val arr = JSONArray()
            for (profile in _characters.value.values) {
                arr.put(JSONObject().apply {
                    put("id", profile.id)
                    put("name", profile.name)
                    put("role", profile.role)
                    put("physicalDescription", profile.physicalDescription)
                    put("signatureOutfit", profile.signatureOutfit)
                    put("hairAndFace", profile.hairAndFace)
                    put("artStyle", profile.artStyle)
                    put("referenceImageBase64", profile.referenceImageBase64)
                    put("promptAnchor", profile.promptAnchor)
                    put("createdAt", profile.createdAt)
                })
            }
            prefs.edit().putString(KEY_CHARACTERS, arr.toString()).apply()
        } catch (e: Exception) {
            Log.e(TAG, "Failed saving character profiles: ${e.message}")
        }
    }

    /**
     * Finds an existing character profile or creates and persists a new one.
     */
    fun getOrCreateProfile(
        name: String,
        contextPrompt: String,
        artStyle: String = "Cinematic 3D Animated",
        referenceImageBase64: String? = null
    ): CharacterVisualProfile {
        val key = name.lowercase().trim()
        val existing = _characters.value[key]
        if (existing != null) {
            Log.d(TAG, "Reusing persistent Character Consistency Anchor for '$name'")
            return existing
        }

        // Generate synthetic visual anchor descriptors
        val hairAndFace = when {
            name.contains("rahul", ignoreCase = true) -> "Black textured undercut hair, sharp brown eyes, athletic build, friendly expression"
            name.contains("priya", ignoreCase = true) -> "Long wavy dark hair, expressive hazel eyes, confident smile"
            name.contains("max", ignoreCase = true) -> "Futuristic cybernetic assistant with glowing cyan LED visor and sleek titanium alloy chassis"
            name.contains("alien", ignoreCase = true) -> "Friendly bioluminescent green alien with large luminous violet eyes"
            name.contains("robot", ignoreCase = true) -> "Streamlined white and neon-emerald android companion with expressive optical sensor"
            else -> "Distinctive facial features, styled hair, memorable expressive face matching $name"
        }

        val signatureOutfit = when {
            name.contains("max", ignoreCase = true) -> "Sleek carbon-fiber nanotech armor with glowing emerald accents"
            name.contains("detective", ignoreCase = true) -> "Classic dark charcoal trench coat with tailored collar"
            else -> "Modern cyberpunk techwear jacket with subtle neon trims"
        }

        val promptAnchor = "EXACT CHARACTER CONSISTENCY: $name, $hairAndFace, wearing $signatureOutfit, rendered in pristine $artStyle, maintaining identical facial structure, color palette and proportions across all scenes."

        val newProfile = CharacterVisualProfile(
            name = name.trim(),
            role = "Featured Character",
            physicalDescription = "$name ($hairAndFace, $signatureOutfit)",
            signatureOutfit = signatureOutfit,
            hairAndFace = hairAndFace,
            artStyle = artStyle,
            referenceImageBase64 = referenceImageBase64,
            promptAnchor = promptAnchor
        )

        val updated = _characters.value.toMutableMap()
        updated[key] = newProfile
        _characters.value = updated
        saveCharacters()

        Log.i(TAG, "Registered new persistent character consistency profile: '$name' (${newProfile.id})")
        return newProfile
    }

    /**
     * Enhances a scene visual prompt with all detected character consistency anchors.
     */
    fun enrichScenePromptWithCharacters(sceneVisualPrompt: String): String {
        val detectedProfiles = _characters.value.values.filter { profile ->
            sceneVisualPrompt.contains(profile.name, ignoreCase = true)
        }

        if (detectedProfiles.isEmpty()) return sceneVisualPrompt

        val anchors = detectedProfiles.joinToString("\n") { "• [CHARACTER DNA: ${it.name}] ${it.promptAnchor}" }
        return "$sceneVisualPrompt\n\n[MANDATORY CHARACTER CONSISTENCY ANCHORS]:\n$anchors"
    }

    /**
     * Returns all stored characters.
     */
    fun getAllCharacters(): List<CharacterVisualProfile> = _characters.value.values.toList()
}
