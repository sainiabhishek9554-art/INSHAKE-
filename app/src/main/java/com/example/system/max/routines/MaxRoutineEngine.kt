package com.example.system.max.routines

import android.content.Context
import android.util.Log
import com.example.system.max.core.MaxEngine
import com.example.system.max.core.MaxToolResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Routine Step defining a single tool execution in a chain.
 */
data class MaxRoutineStep(
    val toolName: String,
    val parameters: Map<String, Any> = emptyMap(),
    val description: String = ""
)

/**
 * Voice-Triggered Routine Entity.
 * e.g. "Good morning" -> [read_weather, summarize_notifications, query_time]
 * e.g. "I'm driving" -> [focus_mode(drive), announce("Driving mode active")]
 */
data class MaxRoutine(
    val id: String,
    val triggerPhrase: String, // e.g. "good morning", "i'm driving", "study mode"
    val displayName: String,
    val steps: List<MaxRoutineStep>,
    val isEnabled: Boolean = true
)

class MaxRoutineEngine(private val context: Context) {

    companion object {
        private const val TAG = "MaxRoutineEngine"
        private const val ROUTINES_FILE = "max_routines.dat"
        @Volatile private var instance: MaxRoutineEngine? = null

        fun getInstance(context: Context): MaxRoutineEngine {
            return instance ?: synchronized(this) {
                instance ?: MaxRoutineEngine(context.applicationContext).also { instance = it }
            }
        }
    }

    private val _routines = MutableStateFlow<Map<String, MaxRoutine>>(emptyMap())
    val routines: StateFlow<Map<String, MaxRoutine>> = _routines.asStateFlow()

    init {
        loadRoutines()
        if (_routines.value.isEmpty()) {
            seedBuiltInRoutines()
        }
    }

    /**
     * Seeds default voice routines.
     */
    private fun seedBuiltInRoutines() {
        val goodMorning = MaxRoutine(
            id = "routine_good_morning",
            triggerPhrase = "good morning",
            displayName = "Good Morning Routine",
            steps = listOf(
                MaxRoutineStep("query_time", emptyMap(), "Read current time"),
                MaxRoutineStep("weather", emptyMap(), "Fetch local weather"),
                MaxRoutineStep("summarize_notifications", emptyMap(), "Summarize morning notifications")
            )
        )

        val drivingMode = MaxRoutine(
            id = "routine_driving",
            triggerPhrase = "i'm driving",
            displayName = "Driving Mode Routine",
            steps = listOf(
                MaxRoutineStep("focus_mode", mapOf("mode" to "drive", "enabled" to true), "Enable Driving Focus"),
                MaxRoutineStep("toggle_ai_receptionist", mapOf("enabled" to true), "Turn on AI Receptionist")
            )
        )

        val studyMode = MaxRoutine(
            id = "routine_study",
            triggerPhrase = "study mode",
            displayName = "Study Mode Routine",
            steps = listOf(
                MaxRoutineStep("focus_mode", mapOf("mode" to "study", "enabled" to true), "Enable Do Not Disturb"),
                MaxRoutineStep("dismiss_spam_notifications", emptyMap(), "Clear clutter notifications")
            )
        )

        saveRoutine(goodMorning)
        saveRoutine(drivingMode)
        saveRoutine(studyMode)
    }

    /**
     * Matches input text against routine trigger phrases.
     */
    fun findMatchingRoutine(input: String): MaxRoutine? {
        val lower = input.lowercase().trim()
        return _routines.value.values.find {
            it.isEnabled && (lower == it.triggerPhrase.lowercase() || lower.contains(it.triggerPhrase.lowercase()))
        }
    }

    /**
     * Executes routine steps sequentially.
     */
    suspend fun executeRoutine(routine: MaxRoutine, maxEngine: MaxEngine): List<MaxToolResult> {
        Log.i(TAG, "Executing routine '${routine.displayName}' with ${routine.steps.size} steps")
        val results = mutableListOf<MaxToolResult>()

        for ((index, step) in routine.steps.withIndex()) {
            Log.d(TAG, "Routine '${routine.displayName}' Step ${index + 1}: ${step.toolName}")
            val result = maxEngine.executeSingleToolDirect(step.toolName, step.parameters)
            results.add(result)
        }

        return results
    }

    /**
     * Adds or updates a custom routine.
     */
    fun saveRoutine(routine: MaxRoutine) {
        val current = _routines.value.toMutableMap()
        current[routine.id] = routine
        _routines.value = current
        persistRoutines()
    }

    /**
     * Deletes a routine.
     */
    fun deleteRoutine(routineId: String) {
        val current = _routines.value.toMutableMap()
        current.remove(routineId)
        _routines.value = current
        persistRoutines()
    }

    private fun persistRoutines() {
        try {
            val array = JSONArray()
            _routines.value.values.forEach { r ->
                val rObj = JSONObject().apply {
                    put("id", r.id)
                    put("trigger", r.triggerPhrase)
                    put("name", r.displayName)
                    put("enabled", r.isEnabled)
                    val stepsArr = JSONArray()
                    r.steps.forEach { s ->
                        val sObj = JSONObject().apply {
                            put("tool", s.toolName)
                            put("desc", s.description)
                            val paramsObj = JSONObject()
                            s.parameters.forEach { (k, v) -> paramsObj.put(k, v) }
                            put("params", paramsObj)
                        }
                        stepsArr.put(sObj)
                    }
                    put("steps", stepsArr)
                }
                array.put(rObj)
            }
            val file = File(context.filesDir, ROUTINES_FILE)
            file.writeText(array.toString())
        } catch (e: Exception) {
            Log.e(TAG, "Failed to persist routines: ${e.message}")
        }
    }

    private fun loadRoutines() {
        try {
            val file = File(context.filesDir, ROUTINES_FILE)
            if (!file.exists()) return

            val array = JSONArray(file.readText())
            val loaded = mutableMapOf<String, MaxRoutine>()

            for (i in 0 until array.length()) {
                val rObj = array.getJSONObject(i)
                val id = rObj.getString("id")
                val trigger = rObj.getString("trigger")
                val name = rObj.getString("name")
                val enabled = rObj.optBoolean("enabled", true)

                val stepsList = mutableListOf<MaxRoutineStep>()
                val stepsArr = rObj.getJSONArray("steps")
                for (j in 0 until stepsArr.length()) {
                    val sObj = stepsArr.getJSONObject(j)
                    val tool = sObj.getString("tool")
                    val desc = sObj.optString("desc", "")
                    val paramsMap = mutableMapOf<String, Any>()
                    if (sObj.has("params")) {
                        val pObj = sObj.getJSONObject("params")
                        pObj.keys().forEach { key ->
                            paramsMap[key] = pObj.get(key)
                        }
                    }
                    stepsList.add(MaxRoutineStep(tool, paramsMap, desc))
                }
                loaded[id] = MaxRoutine(id, trigger, name, stepsList, enabled)
            }
            _routines.value = loaded
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load routines: ${e.message}")
        }
    }
}
