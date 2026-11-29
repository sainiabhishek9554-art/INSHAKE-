package com.example.system.max.security

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.util.Log
import java.io.File
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Unified At-Rest Hardware Encryption Manager for INSHAKE / MAX.
 * Protects Settings, Action Logs, Call Summaries, and Local Storage using Android Keystore AES-256-GCM.
 */
class MaxEncryptedStorageManager private constructor(private val context: Context) {

    companion object {
        private const val TAG = "MaxEncryptedStorage"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val MASTER_KEY_ALIAS = "inshake_unified_storage_key_v1"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_IV_LENGTH = 12
        private const val GCM_TAG_LENGTH = 128

        @Volatile
        private var instance: MaxEncryptedStorageManager? = null

        fun getInstance(context: Context): MaxEncryptedStorageManager {
            return instance ?: synchronized(this) {
                instance ?: MaxEncryptedStorageManager(context.applicationContext).also { instance = it }
            }
        }
    }

    init {
        ensureMasterKey()
    }

    private fun ensureMasterKey() {
        try {
            val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            if (!keyStore.containsAlias(MASTER_KEY_ALIAS)) {
                val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
                val spec = KeyGenParameterSpec.Builder(
                    MASTER_KEY_ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
                )
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    .build()
                keyGen.init(spec)
                keyGen.generateKey()
                Log.i(TAG, "Master AES-256-GCM Storage Key generated in Android KeyStore")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to create Master Key: ${e.message}")
        }
    }

    private fun getSecretKey(): SecretKey? {
        return try {
            val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            keyStore.getKey(MASTER_KEY_ALIAS, null) as? SecretKey
        } catch (e: Exception) {
            Log.e(TAG, "KeyStore retrieval failed: ${e.message}")
            null
        }
    }

    fun encryptString(plainText: String): String {
        if (plainText.isBlank()) return plainText
        return try {
            val key = getSecretKey() ?: return plainText
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, key)
            val iv = cipher.iv
            val cipherBytes = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
            val combined = ByteArray(iv.size + cipherBytes.size)
            System.arraycopy(iv, 0, combined, 0, iv.size)
            System.arraycopy(cipherBytes, 0, combined, iv.size, cipherBytes.size)
            Base64.encodeToString(combined, Base64.NO_WRAP)
        } catch (e: Exception) {
            Log.w(TAG, "Encryption fallback: ${e.message}")
            plainText
        }
    }

    fun decryptString(cipherText: String): String {
        if (cipherText.isBlank()) return cipherText
        return try {
            val key = getSecretKey() ?: return cipherText
            val combined = Base64.decode(cipherText, Base64.NO_WRAP)
            if (combined.size <= GCM_IV_LENGTH) return cipherText

            val iv = ByteArray(GCM_IV_LENGTH)
            val encryptedBytes = ByteArray(combined.size - GCM_IV_LENGTH)
            System.arraycopy(combined, 0, iv, 0, GCM_IV_LENGTH)
            System.arraycopy(combined, GCM_IV_LENGTH, encryptedBytes, 0, encryptedBytes.size)

            val cipher = Cipher.getInstance(TRANSFORMATION)
            val spec = GCMParameterSpec(GCM_TAG_LENGTH, iv)
            cipher.init(Cipher.DECRYPT_MODE, key, spec)
            String(cipher.doFinal(encryptedBytes), Charsets.UTF_8)
        } catch (e: Exception) {
            cipherText
        }
    }

    fun writeEncryptedFile(fileName: String, content: String) {
        try {
            val file = File(context.filesDir, fileName)
            val encrypted = encryptString(content)
            file.writeText(encrypted)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to write encrypted file $fileName: ${e.message}")
        }
    }

    fun readEncryptedFile(fileName: String): String? {
        return try {
            val file = File(context.filesDir, fileName)
            if (!file.exists()) return null
            decryptString(file.readText())
        } catch (e: Exception) {
            Log.e(TAG, "Failed to read encrypted file $fileName: ${e.message}")
            null
        }
    }
}
