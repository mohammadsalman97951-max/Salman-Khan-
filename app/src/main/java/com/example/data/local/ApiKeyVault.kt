package com.example.data.local

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.util.Log
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Encrypts and stores user-supplied API keys using the Android Keystore (AES-256-GCM).
 * Keys never leave the device except when sent directly to the chosen AI endpoint.
 */
class ApiKeyVault(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun saveGeminiApiKey(rawKey: String): Boolean {
        val trimmed = rawKey.trim()
        if (trimmed.isEmpty()) return false
        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
            val iv = cipher.iv
            val encrypted = cipher.doFinal(trimmed.toByteArray(Charsets.UTF_8))
            prefs.edit()
                .putString(KEY_GEMINI_CIPHER, Base64.encodeToString(encrypted, Base64.NO_WRAP))
                .putString(KEY_GEMINI_IV, Base64.encodeToString(iv, Base64.NO_WRAP))
                .commit()
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to encrypt API key with Android Keystore", e)
            false
        }
    }

    fun getGeminiApiKey(): String? {
        val cipherB64 = prefs.getString(KEY_GEMINI_CIPHER, null) ?: return null
        val ivB64 = prefs.getString(KEY_GEMINI_IV, null) ?: return null
        return try {
            val iv = Base64.decode(ivB64, Base64.NO_WRAP)
            val encrypted = Base64.decode(cipherB64, Base64.NO_WRAP)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(
                Cipher.DECRYPT_MODE,
                getOrCreateSecretKey(),
                GCMParameterSpec(GCM_TAG_BITS, iv)
            )
            String(cipher.doFinal(encrypted), Charsets.UTF_8)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to decrypt API key", e)
            null
        }
    }

    fun hasGeminiApiKey(): Boolean = !getGeminiApiKey().isNullOrBlank()

    fun getMaskedGeminiKey(): String {
        val key = getGeminiApiKey().orEmpty()
        if (key.length <= 8) return if (key.isEmpty()) "" else "••••••••"
        return "${key.take(4)}••••••••••••${key.takeLast(4)}"
    }

    fun clearGeminiApiKey() {
        prefs.edit()
            .remove(KEY_GEMINI_CIPHER)
            .remove(KEY_GEMINI_IV)
            .commit()
    }

    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val keyGenerator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            ANDROID_KEYSTORE
        )
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    companion object {
        private const val TAG = "ApiKeyVault"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "yesmin_ai_gemini_master_key"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_TAG_BITS = 128
        private const val PREFS_NAME = "yesmin_secure_vault"
        private const val KEY_GEMINI_CIPHER = "gemini_cipher"
        private const val KEY_GEMINI_IV = "gemini_iv"
    }
}
