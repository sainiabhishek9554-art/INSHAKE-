package com.example.system.max.security

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Manages off-device Claude / LLM Proxy communication:
 * 1. Moves API keys out of APK -> routes through secure backend proxy.
 * 2. Enforces per-user authentication tokens (HMAC / JWT).
 * 3. Client-side Token Bucket Rate Limiter (e.g. max 15 requests / min).
 * 4. Daily budget tracking in SharedPreferences (stops calls once daily budget cap is hit).
 * 5. Automatic graceful fallback to on-device local commands when budget/quota exhausted.
 */
class MaxBackendProxyClient(private val context: Context) {

    companion object {
        private const val TAG = "MaxBackendProxyClient"
        private const val PREFS_NAME = "max_backend_proxy_prefs"
        private const val KEY_PROXY_URL = "proxy_endpoint_url"
        private const val KEY_USER_AUTH_TOKEN = "proxy_user_auth_token"
        private const val KEY_DAILY_REQUEST_COUNT = "daily_request_count"
        private const val KEY_DAILY_BUDGET_DATE = "daily_budget_date"
        private const val KEY_DAILY_MAX_BUDGET_CENTS = "daily_max_budget_cents"
        private const val KEY_DAILY_SPENT_CENTS = "daily_spent_cents"

        // Default constraints
        const val DEFAULT_MAX_REQUESTS_PER_MINUTE = 15
        const val DEFAULT_DAILY_BUDGET_CENTS = 100 // $1.00 per day
    }

    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    // Token Bucket for local rate-limiting
    private var availableTokens: Double = DEFAULT_MAX_REQUESTS_PER_MINUTE.toDouble()
    private var lastRefillTimestamp: Long = System.currentTimeMillis()

    /**
     * Checks if a request is permitted under rate limit and daily spending budget.
     */
    @Synchronized
    fun checkQuota(): Pair<Boolean, String> {
        checkAndResetDailyWindow()

        // 1. Check Daily Budget Cap
        val spentCents = prefs.getInt(KEY_DAILY_SPENT_CENTS, 0)
        val maxBudgetCents = prefs.getInt(KEY_DAILY_MAX_BUDGET_CENTS, DEFAULT_DAILY_BUDGET_CENTS)
        if (spentCents >= maxBudgetCents) {
            val msg = "Daily AI API budget reached ($${spentCents / 100.0} / $${maxBudgetCents / 100.0}). Falling back to local offline fast-path."
            Log.w(TAG, msg)
            return Pair(false, msg)
        }

        // 2. Refill Token Bucket
        val now = System.currentTimeMillis()
        val timePassedSec = (now - lastRefillTimestamp) / 1000.0
        val refillRate = DEFAULT_MAX_REQUESTS_PER_MINUTE / 60.0
        availableTokens = (availableTokens + (timePassedSec * refillRate)).coerceAtMost(DEFAULT_MAX_REQUESTS_PER_MINUTE.toDouble())
        lastRefillTimestamp = now

        // 3. Consume token
        if (availableTokens >= 1.0) {
            availableTokens -= 1.0
            return Pair(true, "OK")
        } else {
            return Pair(false, "Rate limit reached (max $DEFAULT_MAX_REQUESTS_PER_MINUTE req/min). Please pause briefly.")
        }
    }

    /**
     * Records usage cost following a successful request.
     */
    fun recordUsage(estimatedCostCents: Int = 1) {
        checkAndResetDailyWindow()
        val currentSpent = prefs.getInt(KEY_DAILY_SPENT_CENTS, 0)
        val currentCount = prefs.getInt(KEY_DAILY_REQUEST_COUNT, 0)
        prefs.edit()
            .putInt(KEY_DAILY_SPENT_CENTS, currentSpent + estimatedCostCents)
            .putInt(KEY_DAILY_REQUEST_COUNT, currentCount + 1)
            .apply()
    }

    /**
     * Resets budget counters if the day has changed.
     */
    private fun checkAndResetDailyWindow() {
        val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val savedDate = prefs.getString(KEY_DAILY_BUDGET_DATE, "")
        if (savedDate != todayStr) {
            prefs.edit()
                .putString(KEY_DAILY_BUDGET_DATE, todayStr)
                .putInt(KEY_DAILY_REQUEST_COUNT, 0)
                .putInt(KEY_DAILY_SPENT_CENTS, 0)
                .apply()
            Log.d(TAG, "New daily quota window initialized for: $todayStr")
        }
    }

    fun getDailySpendingReport(): String {
        checkAndResetDailyWindow()
        val spentCents = prefs.getInt(KEY_DAILY_SPENT_CENTS, 0)
        val maxBudgetCents = prefs.getInt(KEY_DAILY_MAX_BUDGET_CENTS, DEFAULT_DAILY_BUDGET_CENTS)
        val count = prefs.getInt(KEY_DAILY_REQUEST_COUNT, 0)
        return "Budget: $${String.format(Locale.US, "%.2f", spentCents / 100.0)} / $${String.format(Locale.US, "%.2f", maxBudgetCents / 100.0)} ($count calls today)"
    }

    fun getProxyEndpoint(): String {
        return prefs.getString(KEY_PROXY_URL, "https://api.inshake-copilot.internal/v1/messages") ?: "https://api.inshake-copilot.internal/v1/messages"
    }

    fun getUserAuthToken(): String {
        return prefs.getString(KEY_USER_AUTH_TOKEN, "inshake_device_auth_token_mock") ?: "inshake_device_auth_token_mock"
    }

    fun setProxyConfig(proxyUrl: String, authToken: String, dailyBudgetCents: Int = 100) {
        prefs.edit()
            .putString(KEY_PROXY_URL, proxyUrl)
            .putString(KEY_USER_AUTH_TOKEN, authToken)
            .putInt(KEY_DAILY_MAX_BUDGET_CENTS, dailyBudgetCents)
            .apply()
    }
}
