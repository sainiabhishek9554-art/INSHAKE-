package com.example.system.social

import android.content.Context
import android.util.Log
import com.example.data.local.SystemConfigCacheDao
import com.example.data.model.SystemConfigCacheEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * SocialActionApprovalManager: Enforces opt-in safety guards per action-type per app.
 *
 * For potentially account-affecting operations (commenting, posting), narrating what
 * the AI is about to do on the first execution, and remembering user approvals via settings toggles.
 */
class SocialActionApprovalManager(
    private val systemConfigDao: SystemConfigCacheDao? = null,
    private val context: Context? = null
) {

    companion object {
        private const val TAG = "SocialApprovalManager"
        private const val PREFS_NAME = "inshake_social_approvals"
    }

    /**
     * Checks if master automation permission for an app (e.g. 'instagram', 'whatsapp', 'telegram') is enabled.
     */
    suspend fun isMasterPermissionGranted(app: String): Boolean = withContext(Dispatchers.IO) {
        val key = makeApprovalKey(app, "MASTER_PERMISSION")
        try {
            val config = systemConfigDao?.getConfig(key)
            if (config != null) {
                return@withContext config.configValue.equals("true", ignoreCase = true)
            }
            if (context != null) {
                val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                if (prefs.contains(key)) {
                    return@withContext prefs.getBoolean(key, true)
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Error checking master permission for $app: ${e.message}")
        }
        true // Enabled by default unless explicitly revoked in settings
    }

    /**
     * Returns true if user has already granted ongoing approval for this action type on this app.
     */
    suspend fun isActionApproved(app: String, action: String): Boolean = withContext(Dispatchers.IO) {
        // Read actions and reactions are safe and approved by default
        if (action.equals("read", ignoreCase = true) || action.equals("like", ignoreCase = true)) {
            return@withContext true
        }

        val key = makeApprovalKey(app, action)
        try {
            // Check Room SystemConfigCacheDao
            val config = systemConfigDao?.getConfig(key)
            if (config != null) {
                return@withContext config.configValue.equals("true", ignoreCase = true)
            }

            // Fallback to SharedPreferences
            if (context != null) {
                val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                if (prefs.contains(key)) {
                    return@withContext prefs.getBoolean(key, false)
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Error checking approval for $key: ${e.message}")
        }
        false
    }

    /**
     * Stores user's approval setting for subsequent automated actions.
     */
    suspend fun setActionApproved(app: String, action: String, approved: Boolean) = withContext(Dispatchers.IO) {
        val key = makeApprovalKey(app, action)
        try {
            systemConfigDao?.saveConfig(
                SystemConfigCacheEntity(
                    configKey = key,
                    configValue = approved.toString(),
                    version = "1.0",
                    hash = "",
                    lastUpdatedAt = System.currentTimeMillis(),
                    description = "Social action approval for $app:$action"
                )
            )

            if (context != null) {
                context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .putBoolean(key, approved)
                    .apply()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error storing approval for $key: ${e.message}", e)
        }
    }

    /**
     * Generates a spoken narration string before executing the action.
     */
    fun buildNarrationPrompt(app: String, action: String, target: String?, content: String?): String {
        val targetDesc = if (!target.isNullOrBlank()) " on $target" else ""
        return when (action.lowercase()) {
            "comment" -> "Posting this comment$targetDesc: \"${content ?: ""}\"."
            "reply" -> "Replying$targetDesc with: \"${content ?: ""}\"."
            "like" -> "Liking the latest post$targetDesc."
            "read" -> "Reading the latest screen content from $app."
            else -> "Executing $action on $app."
        }
    }

    private fun makeApprovalKey(app: String, action: String): String {
        return "OPT_IN_APPROVAL_${app.uppercase()}_${action.uppercase()}"
    }
}
