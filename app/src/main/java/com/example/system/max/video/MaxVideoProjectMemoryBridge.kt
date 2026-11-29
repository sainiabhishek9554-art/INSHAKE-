package com.example.system.max.video

import android.content.Context
import android.util.Log
import com.example.data.local.AppDatabase
import com.example.data.model.MemoryItem
import com.example.system.max.memory.MaxPersonalMemoryManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Phase 1 Memory Bridge for Video Engine.
 * Recalls user preferences (style, pacing, preferred voice actors) and character lore across sessions,
 * and persists newly created characters and video project archives into Room long-term memory.
 */
class MaxVideoProjectMemoryBridge private constructor(private val context: Context) {

    companion object {
        private const val TAG = "MaxVideoMemoryBridge"
        @Volatile private var instance: MaxVideoProjectMemoryBridge? = null

        fun getInstance(context: Context): MaxVideoProjectMemoryBridge {
            return instance ?: synchronized(this) {
                instance ?: MaxVideoProjectMemoryBridge(context.applicationContext).also { instance = it }
            }
        }
    }

    private val personalMemory = MaxPersonalMemoryManager.getInstance(context)
    private val database = AppDatabase.getDatabase(context)
    private val coroutineScope = CoroutineScope(Dispatchers.IO + Job())

    /**
     * Detects known characters or alias names inside a user's video prompt.
     */
    fun detectCharactersInTopic(topic: String): List<String> {
        val detected = mutableListOf<String>()
        val lower = topic.lowercase()

        // 1. Check known contact aliases from Phase 1 Memory
        val aliases = personalMemory.aliases.value
        for ((alias, entry) in aliases) {
            if (lower.contains(alias) || lower.contains(entry.resolvedTarget.lowercase())) {
                detected.add(entry.resolvedTarget)
            }
        }

        // 2. Common character keywords
        val standardArchetypes = listOf("Rahul", "Priya", "Max", "Vikram", "Boss", "Aman", "Rohan")
        for (name in standardArchetypes) {
            if (lower.contains(name.lowercase()) && !detected.contains(name)) {
                detected.add(name)
            }
        }

        return detected
    }

    /**
     * Recalls stated video preferences from Phase 1 memory store.
     */
    fun recallVideoPreferences(): Map<String, String> {
        val prefs = mutableMapOf<String, String>()
        val lang = personalMemory.preferences.value.preferredLanguage
        prefs["preferredLanguage"] = lang
        prefs["defaultStyle"] = "Cinematic 4K"
        prefs["defaultVoice"] = "Charon Deep Atmospheric"
        return prefs
    }

    /**
     * Stores a finished video project narrative into Room database long-term memory.
     */
    fun recordCompletedVideoProject(title: String, prompt: String, style: String) {
        coroutineScope.launch {
            try {
                val memoryItem = MemoryItem(
                    category = "USER_PREFERENCE",
                    title = "Video Project: $title",
                    detail = "User created video project about '$prompt' using style '$style'.",
                    timestamp = System.currentTimeMillis()
                )
                database.memoryDao().insertMemory(memoryItem)
                Log.d(TAG, "Persisted video project to Room long-term memory: $title")
            } catch (e: Exception) {
                Log.w(TAG, "Failed to persist video project to Room memory: ${e.message}")
            }
        }
    }
}
