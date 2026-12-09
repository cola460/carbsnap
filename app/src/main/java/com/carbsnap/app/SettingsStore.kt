package com.carbsnap.app

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

class SettingsStore(context: Context) {

    private val prefs: SharedPreferences = createPrefs(context)

    fun apiKey(): String = prefs.getString(KEY_API_KEY, "") ?: ""

    fun setApiKey(value: String) {
        prefs.edit().putString(KEY_API_KEY, value.trim()).apply()
    }

    var appLanguage: AppLanguage
        get() {
            val raw = prefs.getString(KEY_LANGUAGE, AppLanguage.SYSTEM.name)
            return runCatching { AppLanguage.valueOf(raw ?: AppLanguage.SYSTEM.name) }
                .getOrDefault(AppLanguage.SYSTEM)
        }
        set(value) {
            prefs.edit().putString(KEY_LANGUAGE, value.name).apply()
        }

    companion object {
        const val MODEL = "gemini-3.8-flash"
        private const val KEY_API_KEY = "api_key_proxyapi"
        private const val KEY_LANGUAGE = "app_language"

        fun createPrefs(context: Context): SharedPreferences {
            return try {
                val masterKey = MasterKey.Builder(context)
                    .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                    .build()
                EncryptedSharedPreferences.create(
                    context,
                    "carbsnap_secure",
                    masterKey,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
                )
            } catch (_: Exception) {
                // Если на устройстве сломано хранилище ключей — не роняем приложение.
                context.getSharedPreferences("carbsnap_fallback", Context.MODE_PRIVATE)
            }
        }
    }
}
