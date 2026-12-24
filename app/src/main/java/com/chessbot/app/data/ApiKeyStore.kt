package com.chessbot.app.data

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/** User-provided Gemini key encrypted at rest on this device. */
class ApiKeyStore(context: Context) {
    private val preferences = EncryptedSharedPreferences.create(
        context,
        "chessbot_secure_settings",
        MasterKey.Builder(context).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build(),
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    fun save(apiKey: String) {
        preferences.edit().putString(KEY_GEMINI, apiKey).apply()
    }

    fun read(): String? = preferences.getString(KEY_GEMINI, null)
    fun clear() { preferences.edit().remove(KEY_GEMINI).apply() }

    private companion object { const val KEY_GEMINI = "gemini_api_key" }
}
