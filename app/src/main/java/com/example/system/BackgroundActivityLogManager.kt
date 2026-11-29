package com.example.system

import android.content.Context
import android.content.SharedPreferences
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@JsonClass(generateAdapter = true)
data class BackgroundActivityItem(
    val id: String = System.currentTimeMillis().toString(),
    val timestamp: Long = System.currentTimeMillis(),
    val title: String,
    val description: String,
    val category: String = "AI_AGENT", // "MESSAGE", "VOICE", "ALARM", "CALL", "SECURITY", "SYSTEM"
    val appSource: String? = null, // "WhatsApp", "SMS", "Instagram", "System", "Voice"
    val actionPayload: String? = null,
    val status: String = "COMPLETED" // "COMPLETED", "PROCESSED", "PENDING_CONFIRMATION"
) {
    val formattedTime: String
        get() = SimpleDateFormat("MMM dd, hh:mm a", Locale.getDefault()).format(Date(timestamp))
}

/**
 * BackgroundActivityLogManager: Records and manages background copilot operations
 * and notifications processed while the user was away or using other apps.
 */
object BackgroundActivityLogManager {

    private const val PREFS_NAME = "inshake_background_activity_prefs"
    private const val KEY_ACTIVITIES = "background_activities_json"
    private const val MAX_LOG_ENTRIES = 80

    private val moshi = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()
    private val listType = Types.newParameterizedType(List::class.java, BackgroundActivityItem::class.java)
    private val adapter = moshi.adapter<List<BackgroundActivityItem>>(listType)

    private val _activityLogs = MutableStateFlow<List<BackgroundActivityItem>>(emptyList())
    val activityLogs: StateFlow<List<BackgroundActivityItem>> = _activityLogs.asStateFlow()

    private var prefs: SharedPreferences? = null

    fun initialize(context: Context) {
        if (prefs == null) {
            prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            loadActivities()
        }
    }

    fun logActivity(
        title: String,
        description: String,
        category: String = "AI_AGENT",
        appSource: String? = null,
        actionPayload: String? = null,
        status: String = "COMPLETED"
    ) {
        val newItem = BackgroundActivityItem(
            title = title,
            description = description,
            category = category,
            appSource = appSource,
            actionPayload = actionPayload,
            status = status
        )

        val current = _activityLogs.value.toMutableList()
        current.add(0, newItem)
        val trimmed = if (current.size > MAX_LOG_ENTRIES) current.take(MAX_LOG_ENTRIES) else current
        _activityLogs.value = trimmed
        saveActivities(trimmed)
    }

    fun clearLogs() {
        _activityLogs.value = emptyList()
        prefs?.edit()?.remove(KEY_ACTIVITIES)?.apply()
    }

    private fun loadActivities() {
        val json = prefs?.getString(KEY_ACTIVITIES, null)
        if (!json.isNullOrBlank()) {
            try {
                val loaded = adapter.fromJson(json) ?: emptyList()
                _activityLogs.value = loaded
                return
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        _activityLogs.value = emptyList()
    }

    private fun saveActivities(items: List<BackgroundActivityItem>) {
        try {
            val json = adapter.toJson(items)
            prefs?.edit()?.putString(KEY_ACTIVITIES, json)?.apply()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
