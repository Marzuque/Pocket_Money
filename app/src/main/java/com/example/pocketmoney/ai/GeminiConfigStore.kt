package com.example.pocketmoney.ai

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.io.IOException
import java.security.GeneralSecurityException
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

data class GeminiSettings(
    val apiKey: String,
    val model: String,
    val geminiEnabled: Boolean = false,
    val monitorAllApps: Boolean = false,
    val keyStorageError: String? = null
) {
    val hasApiKey: Boolean
        get() = apiKey.isNotBlank()
}

class GeminiConfigStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    fun load(): GeminiSettings {
        val apiKeyResult = loadApiKey()
        val model = prefs.getString(KEY_MODEL, DEFAULT_MODEL)
            ?.takeIf { it in SUPPORTED_MODELS }
            ?: DEFAULT_MODEL

        return GeminiSettings(
            apiKey = apiKeyResult.value,
            model = model,
            geminiEnabled = prefs.getBoolean(KEY_GEMINI_ENABLED, false) &&
                prefs.getBoolean(KEY_GEMINI_CONSENT, false),
            monitorAllApps = prefs.getBoolean(KEY_MONITOR_ALL_APPS, false),
            keyStorageError = apiKeyResult.error
        )
    }

    fun save(
        apiKey: String,
        model: String,
        geminiEnabled: Boolean,
        monitorAllApps: Boolean
    ): String? {
        val normalizedModel = model.takeIf { it in SUPPORTED_MODELS } ?: DEFAULT_MODEL
        val editor = prefs.edit()
            .remove(KEY_LEGACY_API_KEY)
            .putString(KEY_MODEL, normalizedModel)
            .putBoolean(KEY_GEMINI_ENABLED, geminiEnabled)
            .putBoolean(KEY_GEMINI_CONSENT, geminiEnabled)
            .putBoolean(KEY_MONITOR_ALL_APPS, monitorAllApps)

        return try {
            if (apiKey.isBlank()) {
                editor.remove(KEY_ENCRYPTED_API_KEY)
            } else {
                editor.putString(KEY_ENCRYPTED_API_KEY, encrypt(apiKey.trim()))
            }
            if (editor.commit()) {
                null
            } else {
                "Could not save AI settings. Please try again."
            }
        } catch (_: GeneralSecurityException) {
            "Could not securely save the API key. Please try again."
        } catch (_: IOException) {
            "Could not securely save the API key. Please try again."
        }
    }

    private fun loadApiKey(): ApiKeyReadResult {
        val encryptedKey = prefs.getString(KEY_ENCRYPTED_API_KEY, null)
        if (!encryptedKey.isNullOrBlank()) {
            return try {
                ApiKeyReadResult(decrypt(encryptedKey))
            } catch (_: GeneralSecurityException) {
                ApiKeyReadResult("", KEY_STORAGE_ERROR)
            } catch (_: IOException) {
                ApiKeyReadResult("", KEY_STORAGE_ERROR)
            } catch (_: IllegalArgumentException) {
                ApiKeyReadResult("", KEY_STORAGE_ERROR)
            }
        }

        val legacyKey = prefs.getString(KEY_LEGACY_API_KEY, null)?.trim().orEmpty()
        if (legacyKey.isBlank()) {
            return ApiKeyReadResult("")
        }

        return try {
            val encryptedLegacyKey = encrypt(legacyKey)
            if (!prefs.edit()
                    .putString(KEY_ENCRYPTED_API_KEY, encryptedLegacyKey)
                    .remove(KEY_LEGACY_API_KEY)
                    .commit()
            ) {
                ApiKeyReadResult("", KEY_STORAGE_ERROR)
            } else {
                ApiKeyReadResult(legacyKey)
            }
        } catch (_: GeneralSecurityException) {
            ApiKeyReadResult("", KEY_STORAGE_ERROR)
        } catch (_: IOException) {
            ApiKeyReadResult("", KEY_STORAGE_ERROR)
        }
    }

    @Throws(GeneralSecurityException::class, IOException::class)
    private fun encrypt(value: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
        val encrypted = cipher.iv + cipher.doFinal(value.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(encrypted, Base64.NO_WRAP)
    }

    @Throws(GeneralSecurityException::class, IOException::class)
    private fun decrypt(value: String): String {
        val encrypted = Base64.decode(value, Base64.NO_WRAP)
        if (encrypted.size <= GCM_IV_LENGTH_BYTES) {
            throw GeneralSecurityException("Invalid encrypted API key")
        }
        val iv = encrypted.copyOfRange(0, GCM_IV_LENGTH_BYTES)
        val ciphertext = encrypted.copyOfRange(GCM_IV_LENGTH_BYTES, encrypted.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(
            Cipher.DECRYPT_MODE,
            getOrCreateSecretKey(),
            GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv)
        )
        return String(cipher.doFinal(ciphertext), Charsets.UTF_8)
    }

    @Throws(GeneralSecurityException::class, IOException::class)
    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEY_STORE)
        keyStore.load(null)
        val existingKey = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existingKey != null) {
            return existingKey
        }

        val keyGenerator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            ANDROID_KEY_STORE
        )
        keyGenerator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build()
        )
        return keyGenerator.generateKey()
    }

    private data class ApiKeyReadResult(
        val value: String,
        val error: String? = null
    )

    companion object {
        private const val PREFS_NAME = "pocket_money_ai_preferences"
        private const val KEY_LEGACY_API_KEY = "gemini_api_key"
        private const val KEY_ENCRYPTED_API_KEY = "encrypted_gemini_api_key"
        private const val KEY_MODEL = "gemini_model"
        private const val KEY_GEMINI_ENABLED = "gemini_enabled"
        private const val KEY_GEMINI_CONSENT = "gemini_data_sharing_consent"
        private const val KEY_MONITOR_ALL_APPS = "monitor_all_apps"
        private const val KEY_ALIAS = "pomo_gemini_api_key"
        private const val ANDROID_KEY_STORE = "AndroidKeyStore"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_IV_LENGTH_BYTES = 12
        private const val GCM_TAG_LENGTH_BITS = 128
        private const val KEY_STORAGE_ERROR =
            "The saved API key could not be decrypted. Replace it in AI Settings."
        const val MODEL_FLASH_LITE = "gemini-3.5-flash-lite"
        const val MODEL_HYDROGEN = "gemini-4-hydrogen"
        const val DEFAULT_MODEL = MODEL_FLASH_LITE

        val SUPPORTED_MODELS = setOf(
            MODEL_FLASH_LITE,
            MODEL_HYDROGEN
        )
    }
}
