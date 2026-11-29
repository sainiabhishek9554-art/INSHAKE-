package com.example.system.social

import android.content.Context
import android.util.Log
import com.example.data.local.SocialAuditLogDao
import com.example.data.local.SystemConfigCacheDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * SocialRateLimiter: Enforces configurable per-app hourly rate limits
 * to prevent spamming, automation detection, or platform restrictions.
 */
class SocialRateLimiter(
    private val auditLogDao: SocialAuditLogDao?,
    private val systemConfigDao: SystemConfigCacheDao? = null,
    private val context: Context? = null
) {

    companion object {
        private const val TAG = "SocialRateLimiter"
        private const val PREFS_NAME = "inshake_social_rate_limits"
        private const val ONE_HOUR_MILLIS = 60 * 60 * 1000L

        // Safe default hourly thresholds per application
        val DEFAULT_LIMITS = mapOf(
            "instagram" to 15,
            "whatsapp" to 30,
            "telegram" to 60
        )
    }

    /**
     * Gets the configured maximum actions allowed per hour for an app.
     */
    suspend fun getMaxHourlyLimit(app: String): Int = withContext(Dispatchers.IO) {
        val appKey = app.lowercase().trim()
        val defaultVal = DEFAULT_LIMITS[appKey] ?: 20
        try {
            val prefKey = "RATE_LIMIT_${appKey.uppercase()}"
            val config = systemConfigDao?.getConfig(prefKey)
            if (config != null) {
                return@withContext config.configValue.toIntOrNull() ?: defaultVal
            }

            if (context != null) {
                val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                if (prefs.contains(prefKey)) {
                    return@withContext prefs.getInt(prefKey, defaultVal)
                }
            }
            defaultVal
        } catch (e: Exception) {
            defaultVal
        }
    }

    /**
     * Checks if executing an automated action on the specified app is currently within rate limits.
     * Returns a Pair: (allowed: Boolean, message: String).
     */
    suspend fun checkRateLimit(app: String): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        if (auditLogDao == null) return@withContext Pair(true, "Allowed")

        val appKey = app.lowercase().trim()
        val limit = getMaxHourlyLimit(appKey)
        val oneHourAgo = System.currentTimeMillis() - ONE_HOUR_MILLIS

        val currentCount = try {
            auditLogDao.countActionsSince(appKey, oneHourAgo)
        } catch (e: Exception) {
            Log.w(TAG, "Failed to query recent actions count: ${e.message}")
            0
        }

        if (currentCount >= limit) {
            val warning = "🛑 **Safety Rate Limit Exceeded**: You've reached your hourly limit ($currentCount/$limit actions in the last 60 minutes) for $app. Automated actions paused to protect your account against platform rate limits."
            return@withContext Pair(false, warning)
        }

        val remaining = limit - currentCount
        Pair(true, "Allowed ($remaining/$limit hourly actions remaining)")
    }
}
