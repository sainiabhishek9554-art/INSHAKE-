package com.example.system

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.database.Cursor
import android.provider.ContactsContract
import android.util.Log
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * ContactIndex: Pre-cached in-memory index of phone contacts
 * for sub-millisecond local voice call and messaging resolution in Float Mode.
 */
object ContactIndex {
    private const val TAG = "ContactIndex"

    data class CachedContact(
        val name: String,
        val normalizedName: String,
        val phoneNumber: String,
        val tokens: List<String>,
        val aliases: List<String> = emptyList()
    )

    private val cachedContacts = mutableListOf<CachedContact>()
    private var isInitialized = false

    // Relationship dictionary for Indian Hindi/English colloquial speech
    private val relationshipAliases = mapOf(
        "mom" to listOf("mother", "mummy", "maa", "mataji", "ammi"),
        "mother" to listOf("mom", "mummy", "maa", "mataji", "ammi"),
        "dad" to listOf("father", "papa", "pitaji", "bapu", "abbu"),
        "father" to listOf("dad", "papa", "pitaji", "bapu", "abbu"),
        "brother" to listOf("bhai", "bro", "bhaiya", "veer"),
        "bhai" to listOf("brother", "bro", "bhaiya", "veer"),
        "sister" to listOf("behen", "didi", "sis"),
        "wife" to listOf("patni", "biwi", "mrs"),
        "husband" to listOf("pati", "shohar", "hubby"),
        "boss" to listOf("sir", "manager"),
        "friend" to listOf("dost", "yaar")
    )

    private var isObserverRegistered = false

    fun initialize(context: Context, scope: CoroutineScope) {
        registerContactObserver(context, scope)
        if (isInitialized && cachedContacts.isNotEmpty()) return
        scope.launch(Dispatchers.IO) {
            refresh(context)
        }
    }

    private fun registerContactObserver(context: Context, scope: CoroutineScope) {
        if (isObserverRegistered) return
        try {
            val observer = object : android.database.ContentObserver(android.os.Handler(android.os.Looper.getMainLooper())) {
                override fun onChange(selfChange: Boolean) {
                    super.onChange(selfChange)
                    scope.launch(Dispatchers.IO) {
                        refresh(context)
                    }
                }
            }
            context.contentResolver.registerContentObserver(
                ContactsContract.Contacts.CONTENT_URI,
                true,
                observer
            )
            isObserverRegistered = true
        } catch (e: Exception) {
            Log.w(TAG, "Failed to register contacts content observer: ${e.message}")
        }
    }

    @Synchronized
    fun refresh(context: Context) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
            Log.w(TAG, "READ_CONTACTS permission not granted, ContactIndex empty")
            return
        }

        try {
            val uri = ContactsContract.CommonDataKinds.Phone.CONTENT_URI
            val projection = arrayOf(
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER
            )

            val newCache = mutableListOf<CachedContact>()
            context.contentResolver.query(uri, projection, null, null, null)?.use { cursor: Cursor ->
                val nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                val numberIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)

                while (cursor.moveToNext()) {
                    if (nameIdx >= 0 && numberIdx >= 0) {
                        val name = cursor.getString(nameIdx) ?: continue
                        val rawNumber = cursor.getString(numberIdx) ?: continue
                        val cleanNumber = rawNumber.replace(Regex("[^0-9+]"), "")
                        if (cleanNumber.isBlank()) continue

                        val normName = name.lowercase().trim()
                        val tokens = normName.split(Regex("\\s+")).filter { it.length >= 2 }

                        val aliases = mutableListOf<String>()
                        relationshipAliases.forEach { (relKey, relList) ->
                            if (normName.contains(relKey) || tokens.contains(relKey)) {
                                aliases.addAll(relList)
                                aliases.add(relKey)
                            }
                        }

                        newCache.add(
                            CachedContact(
                                name = name,
                                normalizedName = normName,
                                phoneNumber = cleanNumber,
                                tokens = tokens,
                                aliases = aliases.distinct()
                            )
                        )
                    }
                }
            }

            cachedContacts.clear()
            cachedContacts.addAll(newCache)
            isInitialized = true
            Log.d(TAG, "Cached ${cachedContacts.size} contacts into memory")
        } catch (e: Exception) {
            Log.e(TAG, "Error caching contacts: ${e.message}")
        }
    }

    /**
     * Resolves contact name/number locally in sub-millisecond time.
     * Returns Pair(BestMatch?, ConfidenceScore 0.0 - 1.0)
     */
    fun findContact(query: String): Pair<CachedContact?, Float> {
        val clean = query.lowercase().trim()
            .removePrefix("call to ")
            .removePrefix("call ")
            .removePrefix("dial ")
            .removePrefix("to ")
            .removePrefix("ko ")
            .replace(" ko", "")
            .replace("ko call karo", "")
            .replace("ko phone lagao", "")
            .replace("ko phone karo", "")
            .replace("call karo", "")
            .replace("phone lagao", "")
            .trim()

        if (clean.isBlank()) return Pair(null, 0f)

        // If direct digits/number
        if (clean.matches(Regex("^[+0-9\\-\\s()]{3,}$"))) {
            val phone = clean.replace(Regex("[^0-9+]"), "")
            return Pair(
                CachedContact(
                    name = phone,
                    normalizedName = phone,
                    phoneNumber = phone,
                    tokens = listOf(phone)
                ), 1.0f
            )
        }

        // 1. Exact Match
        val exact = cachedContacts.firstOrNull { it.normalizedName == clean || it.aliases.contains(clean) }
        if (exact != null) {
            return Pair(exact, 1.0f)
        }

        // 2. Token / Prefix Match
        val tokenMatch = cachedContacts.firstOrNull { contact ->
            contact.tokens.any { it == clean || it.startsWith(clean) || clean.startsWith(it) } ||
                    contact.aliases.any { it == clean || it.startsWith(clean) || clean.startsWith(it) }
        }
        if (tokenMatch != null) {
            return Pair(tokenMatch, 0.92f)
        }

        // 3. Fuzzy Levenshtein Distance Match
        var bestContact: CachedContact? = null
        var bestScore = 0f

        for (contact in cachedContacts) {
            val nameScore = similarity(clean, contact.normalizedName)
            val tokenScores = contact.tokens.map { similarity(clean, it) }
            val aliasScores = contact.aliases.map { similarity(clean, it) }

            val topScore = maxOf(nameScore, (tokenScores + aliasScores).maxOrNull() ?: 0f)
            if (topScore > bestScore) {
                bestScore = topScore
                bestContact = contact
            }
        }

        return if (bestScore >= 0.70f) Pair(bestContact, bestScore) else Pair(null, 0f)
    }

    /**
     * Returns top matching contacts for resolving ambiguity.
     */
    fun findCandidates(query: String, limit: Int = 3): List<Pair<CachedContact, Float>> {
        val clean = query.lowercase().trim()
            .removePrefix("call to ")
            .removePrefix("call ")
            .removePrefix("dial ")
            .removePrefix("to ")
            .removePrefix("ko ")
            .replace(" ko", "")
            .replace("ko call karo", "")
            .replace("ko phone lagao", "")
            .replace("ko phone karo", "")
            .replace("call karo", "")
            .replace("phone lagao", "")
            .trim()

        if (clean.isBlank()) return emptyList()

        val results = mutableListOf<Pair<CachedContact, Float>>()
        for (contact in cachedContacts) {
            val nameScore = similarity(clean, contact.normalizedName)
            val tokenScores = contact.tokens.map { similarity(clean, it) }
            val aliasScores = contact.aliases.map { similarity(clean, it) }
            val topScore = maxOf(nameScore, (tokenScores + aliasScores).maxOrNull() ?: 0f)
            if (topScore >= 0.65f) {
                results.add(Pair(contact, topScore))
            }
        }
        return results.sortedByDescending { it.second }.take(limit)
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
