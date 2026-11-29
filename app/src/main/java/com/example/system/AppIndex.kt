package com.example.system

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * AppIndex: Pre-cached in-memory index of installed device applications
 * for sub-millisecond local intent resolution in Float Mode.
 */
object AppIndex {
    private const val TAG = "AppIndex"

    data class CachedApp(
        val label: String,
        val normalizedLabel: String,
        val packageName: String,
        val activityName: String? = null,
        val aliases: List<String> = emptyList()
    )

    private val cachedApps = mutableListOf<CachedApp>()
    private var isInitialized = false

    // Common Hindi/English App Aliases mapping
    private val standardAliases = mapOf(
        "whatsapp" to listOf("wa", "watsapp", "whatsap", "whtsapp"),
        "youtube" to listOf("yt", "you tube", "yutub"),
        "chrome" to listOf("browser", "google chrome", "internet"),
        "camera" to listOf("photo", "camera app", "cam"),
        "gallery" to listOf("photos", "google photos", "album", "gallery app"),
        "calculator" to listOf("calc", "hisaab", "hisab"),
        "clock" to listOf("alarm", "alarms", "ghadi", "timer"),
        "calendar" to listOf("tarikh", "tareekh", "calendar app"),
        "contacts" to listOf("contact", "phonebook", "numbers"),
        "dialer" to listOf("phone", "call", "calling"),
        "messages" to listOf("message", "sms", "text", "inbox"),
        "settings" to listOf("setting", "device settings", "phone settings"),
        "maps" to listOf("google maps", "navigation", "rasta", "map"),
        "gmail" to listOf("mail", "email", "google mail"),
        "spotify" to listOf("music", "songs", "gana"),
        "instagram" to listOf("insta", "ig"),
        "snapchat" to listOf("snap"),
        "telegram" to listOf("tg"),
        "twitter" to listOf("x"),
        "paytm" to listOf("wallet"),
        "phonepe" to listOf("pe"),
        "gpay" to listOf("google pay", "tez")
    )

    private var isReceiverRegistered = false

    fun initialize(context: Context, scope: CoroutineScope) {
        registerChangeReceiver(context, scope)
        if (isInitialized && cachedApps.isNotEmpty()) return
        scope.launch(Dispatchers.IO) {
            refresh(context)
        }
    }

    private fun registerChangeReceiver(context: Context, scope: CoroutineScope) {
        if (isReceiverRegistered) return
        try {
            val filter = android.content.IntentFilter().apply {
                addAction(Intent.ACTION_PACKAGE_ADDED)
                addAction(Intent.ACTION_PACKAGE_REMOVED)
                addDataScheme("package")
            }
            context.applicationContext.registerReceiver(object : android.content.BroadcastReceiver() {
                override fun onReceive(c: Context?, intent: Intent?) {
                    scope.launch(Dispatchers.IO) {
                        c?.let { refresh(it) }
                    }
                }
            }, filter)
            isReceiverRegistered = true
        } catch (e: Exception) {
            Log.w(TAG, "Failed to register package change receiver: ${e.message}")
        }
    }

    @Synchronized
    fun refresh(context: Context) {
        try {
            val pm = context.packageManager
            val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
            }
            val launcherApps = pm.queryIntentActivities(mainIntent, 0)

            val newCache = mutableListOf<CachedApp>()
            for (ri in launcherApps) {
                val label = ri.loadLabel(pm).toString()
                val normLabel = label.lowercase().trim()
                val pkg = ri.activityInfo.packageName
                val act = ri.activityInfo.name

                val aliases = mutableListOf<String>()
                standardAliases.forEach { (key, list) ->
                    if (normLabel.contains(key) || pkg.contains(key)) {
                        aliases.addAll(list)
                        aliases.add(key)
                    }
                }

                newCache.add(
                    CachedApp(
                        label = label,
                        normalizedLabel = normLabel,
                        packageName = pkg,
                        activityName = act,
                        aliases = aliases.distinct()
                    )
                )
            }

            cachedApps.clear()
            cachedApps.addAll(newCache)
            isInitialized = true
            Log.d(TAG, "Cached ${cachedApps.size} installed apps into memory")
        } catch (e: Exception) {
            Log.e(TAG, "Error caching apps: ${e.message}")
        }
    }

    /**
     * Resolves spoken app query to package name in sub-millisecond time.
     * Returns Pair(PackageName, ConfidenceScore 0.0 - 1.0)
     */
    fun findApp(query: String): Pair<CachedApp?, Float> {
        val clean = query.lowercase().trim()
            .removePrefix("open app ")
            .removePrefix("open ")
            .removePrefix("launch ")
            .removePrefix("kholo ")
            .removePrefix("chalao ")
            .removePrefix("chala do ")
            .removePrefix("khol do ")
            .removePrefix("mera ")
            .removePrefix("meri ")
            .replace(" open karo", "")
            .replace(" open kar do", "")
            .replace(" khol do", "")
            .replace(" kholo", "")
            .replace(" chalao", "")
            .replace(" app", "")
            .trim()

        if (clean.isBlank()) return Pair(null, 0f)

        // 1. Exact Normalized Match
        val exact = cachedApps.firstOrNull { it.normalizedLabel == clean || it.aliases.contains(clean) }
        if (exact != null) {
            return Pair(exact, 1.0f)
        }

        // 2. Prefix or Contains Match
        val contains = cachedApps.firstOrNull {
            it.normalizedLabel.startsWith(clean) || clean.startsWith(it.normalizedLabel) ||
                    it.aliases.any { a -> a.startsWith(clean) || clean.startsWith(a) }
        }
        if (contains != null) {
            return Pair(contains, 0.90f)
        }

        // 3. Fuzzy Levenshtein Distance Match
        var bestMatch: CachedApp? = null
        var bestScore = 0f

        for (app in cachedApps) {
            val score1 = similarity(clean, app.normalizedLabel)
            val score2 = app.aliases.maxOfOrNull { similarity(clean, it) } ?: 0f
            val maxScore = maxOf(score1, score2)

            if (maxScore > bestScore) {
                bestScore = maxScore
                bestMatch = app
            }
        }

        return if (bestScore >= 0.70f) Pair(bestMatch, bestScore) else Pair(null, 0f)
    }

    private fun similarity(s1: String, s2: String): Float {
        if (s1 == s2) return 1.0f
        val maxLen = maxOf(s1.length, s2.length)
        if (maxLen == 0) return 1.0f
        val dist = levenshteinDistance(s1, s2)
        return (1.0f - (dist.toFloat() / maxLen.toFloat())).coerceIn(0f, 1f)
    }

    private fun levenshteinDistance(s1: String, s2: String): Int {
        val dp = Array(s1.length + 1) { IntArray(s2.length + 1) }
        for (i in 0..s1.length) dp[i][0] = i
        for (j in 0..s2.length) dp[0][j] = j

        for (i in 1..s1.length) {
            for (j in 1..s2.length) {
                val cost = if (s1[i - 1] == s2[j - 1]) 0 else 1
                dp[i][j] = minOf(
                    dp[i - 1][j] + 1,
                    dp[i][j - 1] + 1,
                    dp[i - 1][j - 1] + cost
                )
            }
        }
        return dp[s1.length][s2.length]
    }
}
