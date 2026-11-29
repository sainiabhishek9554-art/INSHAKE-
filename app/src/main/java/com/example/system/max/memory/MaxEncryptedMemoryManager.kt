package com.example.system.max.memory

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.util.Log
import com.example.data.local.AppDatabase
import com.example.data.local.MemoryDao
import com.example.data.model.MemoryItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import org.json.JSONArray
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Encrypted Long-Term Memory Store for MAX AI.
 * Encrypts sensitive personal memory payloads at rest using Android Keystore AES-256-GCM.
 * Stores:
 * - Facts about the user (Aliases e.g. "bhai = Rahul", relationships, preferences, routines, quiet hours)
 * - Past decisions ("always silence unknown numbers after 11pm", "auto-reply to client calls")
 * - Concise summaries of past conversations/actions — strictly NEVER raw call audio.
 */
class MaxEncryptedMemoryManager(private val context: Context) {

    companion object {
        private const val TAG = "MaxEncryptedMemory"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "max_memory_master_key_v1"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_IV_LENGTH = 12
        private const val GCM_TAG_LENGTH = 128

        @Volatile
        private var instance: MaxEncryptedMemoryManager? = null

        fun getInstance(context: Context): MaxEncryptedMemoryManager {
            return instance ?: synchronized(this) {
                instance ?: MaxEncryptedMemoryManager(context.applicationContext).also { instance = it }
            }
        }
    }

    private val db = AppDatabase.getDatabase(context)
    private val memoryDao: MemoryDao = db.memoryDao()
    private val scope = CoroutineScope(Dispatchers.IO)
    private val personalMemory = MaxPersonalMemoryManager.getInstance(context)

    init {
        ensureMasterKeyExists()
        seedBaselineMemoriesIfEmpty()
    }

    private fun ensureMasterKeyExists() {
        try {
            val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            if (!keyStore.containsAlias(KEY_ALIAS)) {
                val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
                val keyGenParameterSpec = KeyGenParameterSpec.Builder(
                    KEY_ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
                )
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    .build()
                keyGenerator.init(keyGenParameterSpec)
                keyGenerator.generateKey()
                Log.i(TAG, "Initialized AES-256-GCM Master Key in Android KeyStore")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize Android KeyStore master key: ${e.message}")
        }
    }

    private fun getSecretKey(): SecretKey? {
        return try {
            val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        } catch (e: Exception) {
            Log.e(TAG, "Failed to retrieve SecretKey from KeyStore: ${e.message}")
            null
        }
    }

    /**
     * Encrypts plaintext string with AES-256-GCM and returns Base64 encoded payload (IV + Ciphertext).
     */
    fun encrypt(plainText: String): String {
        if (plainText.isBlank()) return plainText
        return try {
            val secretKey = getSecretKey() ?: return plainText
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, secretKey)
            val iv = cipher.iv
            val cipherText = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
            val combined = ByteArray(iv.size + cipherText.size)
            System.arraycopy(iv, 0, combined, 0, iv.size)
            System.arraycopy(cipherText, 0, combined, iv.size, cipherText.size)
            Base64.encodeToString(combined, Base64.NO_WRAP)
        } catch (e: Exception) {
            Log.w(TAG, "Encryption fallback: ${e.message}")
            plainText
        }
    }

    /**
     * Decrypts Base64 encoded payload (IV + Ciphertext) with AES-256-GCM.
     */
    fun decrypt(cipherPayload: String): String {
        if (cipherPayload.isBlank()) return cipherPayload
        return try {
            val secretKey = getSecretKey() ?: return cipherPayload
            val combined = Base64.decode(cipherPayload, Base64.NO_WRAP)
            if (combined.size <= GCM_IV_LENGTH) return cipherPayload

            val iv = ByteArray(GCM_IV_LENGTH)
            val cipherText = ByteArray(combined.size - GCM_IV_LENGTH)
            System.arraycopy(combined, 0, iv, 0, GCM_IV_LENGTH)
            System.arraycopy(combined, GCM_IV_LENGTH, cipherText, 0, cipherText.size)

            val cipher = Cipher.getInstance(TRANSFORMATION)
            val spec = GCMParameterSpec(GCM_TAG_LENGTH, iv)
            cipher.init(Cipher.DECRYPT_MODE, secretKey, spec)
            val decryptedBytes = cipher.doFinal(cipherText)
            String(decryptedBytes, Charsets.UTF_8)
        } catch (e: Exception) {
            // If already plaintext or unencrypted fallback
            cipherPayload
        }
    }

    /**
     * Retrieves all memories with decrypted details.
     */
    fun getAllMemoriesDecrypted(): Flow<List<MemoryItem>> {
        return memoryDao.getAllMemories().map { list ->
            list.map { item ->
                if (item.isEncrypted) {
                    item.copy(detail = decrypt(item.detail))
                } else {
                    item
                }
            }
        }
    }

    /**
     * Saves a durable memory entry with automatic at-rest encryption.
     */
    suspend fun saveMemory(
        category: String,
        title: String,
        detail: String,
        source: String = "USER_INTERACTION",
        tags: List<String> = emptyList(),
        confidence: Float = 0.98f
    ): Long {
        val encryptedDetail = encrypt(detail)
        val tagsJson = JSONArray(tags).toString()
        val item = MemoryItem(
            category = category,
            title = title,
            detail = encryptedDetail,
            confidence = confidence,
            timestamp = System.currentTimeMillis(),
            source = source,
            isEncrypted = true,
            tagsJson = tagsJson
        )
        val id = memoryDao.insertMemory(item)
        Log.i(TAG, "Saved Encrypted Memory #$id [$category] '$title'")
        return id
    }

    /**
     * Updates an existing memory item with encrypted payload.
     */
    suspend fun updateMemory(
        id: Long,
        category: String,
        title: String,
        detail: String,
        tags: List<String> = emptyList()
    ) {
        val encryptedDetail = encrypt(detail)
        val existing = memoryDao.getMemoryById(id) ?: return
        val updated = existing.copy(
            category = category,
            title = title,
            detail = encryptedDetail,
            tagsJson = JSONArray(tags).toString(),
            timestamp = System.currentTimeMillis()
        )
        memoryDao.updateMemory(updated)
        Log.i(TAG, "Updated Memory #$id")
    }

    /**
     * Deletes a single memory record by ID.
     */
    suspend fun deleteMemory(id: Long) {
        memoryDao.deleteMemory(id)
        Log.i(TAG, "Deleted Memory #$id")
    }

    /**
     * Purges ALL memories from the local database.
     */
    suspend fun clearAllMemories() {
        memoryDao.clearMemories()
        Log.w(TAG, "Purged all local AI memories")
    }

    /**
     * Returns raw memory count.
     */
    suspend fun getMemoryCount(): Int = memoryDao.getMemoryCount()

    private fun seedBaselineMemoriesIfEmpty() {
        scope.launch {
            if (memoryDao.getMemoryCount() == 0) {
                saveMemory(
                    category = "CONTACT_ALIAS",
                    title = "Alias: bhai = Rahul",
                    detail = "User refers to brother Rahul as 'bhai'. High priority contact.",
                    source = "EXPLICIT_SETTING",
                    tags = listOf("alias", "contact", "family")
                )
                saveMemory(
                    category = "USER_PREFERENCE",
                    title = "Quiet Hours Routine",
                    detail = "Quiet hours are active between 22:00 (10 PM) and 07:00 (7 AM). Silence non-VIP unknown calls.",
                    source = "EXPLICIT_SETTING",
                    tags = listOf("quiet_hours", "telecom", "preferences")
                )
                saveMemory(
                    category = "PAST_DECISION",
                    title = "Decision: Auto-reject known spam",
                    detail = "User confirmed rule to automatically decline telemarketers and flagged spam callers.",
                    source = "CONFIRMED_DECISION",
                    tags = listOf("security", "telecom", "spam")
                )
            }
        }
    }
}
