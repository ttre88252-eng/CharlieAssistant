package com.charlie.assistant.data

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/**
 * Reemplaza el localStorage del prototipo web: la clave de Gemini se guarda cifrada
 * en disco usando el Android Keystore, nunca en texto plano.
 */
class SecureKeyStore(context: Context) {

    private val masterKey = MasterKey.Builder(context)
        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
        .build()

    private val prefs = EncryptedSharedPreferences.create(
        context,
        "charlie_secure_prefs",
        masterKey,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    fun saveGeminiKey(key: String) = prefs.edit().putString(KEY_GEMINI, key).apply()
    fun getGeminiKey(): String? = prefs.getString(KEY_GEMINI, null)
    fun clearGeminiKey() = prefs.edit().remove(KEY_GEMINI).apply()

    companion object {
        private const val KEY_GEMINI = "gemini_api_key"
    }
}
