package com.example.system.max.optimization

import android.content.Context
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Daily API Cost & Token Budget Tracker for MAX.
 * Enforces configurable daily spending limit (e.g. $0.50 / day).
 * When daily API budget is exhausted, gracefully locks remote LLM calls
 * and falls back to local on-device fast-path intent processing.
 */
data class BudgetStatus(
    val dailyLimitUsd: Double = 0.50,
    val currentSpentUsd: Double = 0.0,
    val isBudgetExhausted: Boolean = false,
    val remainingBudgetUsd: Double = 0.50
)

class MaxApiBudgetManager(private val context: Context) {

    companion object {
        private const val TAG = "MaxApiBudgetManager"
        private const val BUDGET_FILE = "max_daily_budget.dat"
        private const val DEFAULT_DAILY_LIMIT_USD = 0.50
        @Volatile private var instance: MaxApiBudgetManager? = null

        fun getInstance(context: Context): MaxApiBudgetManager {
            return instance ?: synchronized(this) {
                instance ?: MaxApiBudgetManager(context.applicationContext).also { instance = it }
            }
        }
    }

    private val _budgetState = MutableStateFlow(BudgetStatus())
    val budgetState: StateFlow<BudgetStatus> = _budgetState.asStateFlow()

    private var lastRecordedDay: String = getTodayDateString()

    init {
        loadBudget()
    }

    private fun getTodayDateString(): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    }

    private fun checkResetNewDay() {
        val today = getTodayDateString()
        if (today != lastRecordedDay) {
            _budgetState.value = BudgetStatus(
                dailyLimitUsd = _budgetState.value.dailyLimitUsd,
                currentSpentUsd = 0.0,
                isBudgetExhausted = false,
                remainingBudgetUsd = _budgetState.value.dailyLimitUsd
            )
            lastRecordedDay = today
            persistBudget()
            Log.i(TAG, "New day detected ($today): Reset daily API budget state.")
        }
    }

    /**
     * Checks if remote LLM API call is permitted under current daily budget.
     */
    fun canCallApi(): Boolean {
        checkResetNewDay()
        return !_budgetState.value.isBudgetExhausted
    }

    /**
     * Records API expenditure for an executed query.
     */
    fun recordApiCost(costUsd: Double) {
        checkResetNewDay()
        val current = _budgetState.value
        val newSpent = current.currentSpentUsd + costUsd
        val remaining = (current.dailyLimitUsd - newSpent).coerceAtLeast(0.0)
        val isExhausted = newSpent >= current.dailyLimitUsd

        _budgetState.value = current.copy(
            currentSpentUsd = newSpent,
            isBudgetExhausted = isExhausted,
            remainingBudgetUsd = remaining
        )

        if (isExhausted) {
            Log.w(TAG, "🚨 Daily API Budget ($${current.dailyLimitUsd}) EXHAUSTED! Falling back to local on-device processing.")
            postBudgetExhaustedNotification(current.dailyLimitUsd)
        }

        persistBudget()
    }

    private fun postBudgetExhaustedNotification(limitUsd: Double) {
        try {
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? android.app.NotificationManager
            val channelId = "max_budget_channel"

            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                val channel = android.app.NotificationChannel(
                    channelId,
                    "MAX API Budget Alerts",
                    android.app.NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Alerts when daily AI spending budget is reached"
                }
                notificationManager?.createNotificationChannel(channel)
            }

            val notification = androidx.core.app.NotificationCompat.Builder(context, channelId)
                .setSmallIcon(android.R.drawable.ic_dialog_alert)
                .setContentTitle("MAX API Daily Budget Limit Reached ($$limitUsd)")
                .setContentText("MAX is now running in zero-latency fast-path only mode to prevent extra cloud charges.")
                .setPriority(androidx.core.app.NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .build()

            notificationManager?.notify(9911, notification)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to post budget notification: ${e.message}")
        }
    }

    /**
     * Configures custom daily budget limit.
     */
    fun setDailyLimit(limitUsd: Double) {
        val validLimit = limitUsd.coerceAtLeast(0.05)
        val current = _budgetState.value
        _budgetState.value = current.copy(
            dailyLimitUsd = validLimit,
            remainingBudgetUsd = (validLimit - current.currentSpentUsd).coerceAtLeast(0.0),
            isBudgetExhausted = current.currentSpentUsd >= validLimit
        )
        persistBudget()
    }

    private fun persistBudget() {
        try {
            val file = File(context.filesDir, BUDGET_FILE)
            val line = "${_budgetState.value.dailyLimitUsd},${_budgetState.value.currentSpentUsd},$lastRecordedDay"
            file.writeText(line)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to persist daily budget: ${e.message}")
        }
    }

    private fun loadBudget() {
        try {
            val file = File(context.filesDir, BUDGET_FILE)
            if (!file.exists()) return

            val parts = file.readText().split(",")
            if (parts.size >= 3) {
                val limit = parts[0].toDoubleOrNull() ?: DEFAULT_DAILY_LIMIT_USD
                val spent = parts[1].toDoubleOrNull() ?: 0.0
                val day = parts[2].trim()

                if (day == getTodayDateString()) {
                    val remaining = (limit - spent).coerceAtLeast(0.0)
                    _budgetState.value = BudgetStatus(
                        dailyLimitUsd = limit,
                        currentSpentUsd = spent,
                        isBudgetExhausted = spent >= limit,
                        remainingBudgetUsd = remaining
                    )
                    lastRecordedDay = day
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load daily budget: ${e.message}")
        }
    }
}
