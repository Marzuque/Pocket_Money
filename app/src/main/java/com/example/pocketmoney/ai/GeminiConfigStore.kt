package com.example.pocketmoney.ai

import android.content.Context
import com.example.pocketmoney.BuildConfig

data class GeminiSettings(
    val apiKey: String,
    val model: String,
    val geminiEnabled: Boolean,
    val monitorAllApps: Boolean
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
        val storedKey = prefs.getString(KEY_API_KEY, null)?.trim().orEmpty()
        val effectiveKey = storedKey.ifBlank { BuildConfig.GEMINI_API_KEY.trim() }
        val model = prefs.getString(KEY_MODEL, DEFAULT_MODEL)
            ?.takeIf { it in SUPPORTED_MODELS }
            ?: DEFAULT_MODEL

        return GeminiSettings(
            apiKey = effectiveKey,
            model = model,
            geminiEnabled = prefs.getBoolean(KEY_GEMINI_ENABLED, true),
            monitorAllApps = prefs.getBoolean(KEY_MONITOR_ALL_APPS, true)
        )
    }

    fun save(
        apiKey: String,
        model: String,
        geminiEnabled: Boolean,
        monitorAllApps: Boolean
    ) {
        val normalizedModel = model.takeIf { it in SUPPORTED_MODELS } ?: DEFAULT_MODEL
        prefs.edit()
            .putString(KEY_API_KEY, apiKey.trim())
            .putString(KEY_MODEL, normalizedModel)
            .putBoolean(KEY_GEMINI_ENABLED, geminiEnabled)
            .putBoolean(KEY_MONITOR_ALL_APPS, monitorAllApps)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "pocket_money_ai_preferences"
        private const val KEY_API_KEY = "gemini_api_key"
        private const val KEY_MODEL = "gemini_model"
        private const val KEY_GEMINI_ENABLED = "gemini_enabled"
        private const val KEY_MONITOR_ALL_APPS = "monitor_all_apps"

        const val MODEL_FLASH_LITE = "gemini-3.5-flash-lite"
        const val MODEL_HYDROGEN = "gemini-4-hydrogen"
        const val DEFAULT_MODEL = MODEL_FLASH_LITE

        val SUPPORTED_MODELS = setOf(
            MODEL_FLASH_LITE,
            MODEL_HYDROGEN
        )
    }
}
