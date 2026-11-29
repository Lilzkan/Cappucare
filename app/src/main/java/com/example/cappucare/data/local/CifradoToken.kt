package com.example.cappucare.data.local

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

object CifradoToken {
    private const val PREFS_FILE = "cappucare_encrypted_token_prefs"
    private const val KEY_TOKEN = "jwt_encrypted_token"

    private fun getEncryptedSharedPreferences(context: Context): SharedPreferences {
        val masterKey = MasterKey.Builder(context.applicationContext)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()

        return EncryptedSharedPreferences.create(
            context.applicationContext,
            PREFS_FILE,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    fun guardarToken(context: Context, token: String?) {
        try {
            val prefs = getEncryptedSharedPreferences(context)
            if (token.isNullOrEmpty()) {
                prefs.edit().remove(KEY_TOKEN).apply()
            } else {
                prefs.edit().putString(KEY_TOKEN, token).apply()
            }
        } catch (_: Exception) {
        }
    }

    fun obtenerToken(context: Context): String? {
        return try {
            val prefs = getEncryptedSharedPreferences(context)
            prefs.getString(KEY_TOKEN, null)
        } catch (_: Exception) {
            null
        }
    }

    fun borrarToken(context: Context) {
        try {
            val prefs = getEncryptedSharedPreferences(context)
            prefs.edit().clear().apply()
        } catch (_: Exception) {
        }
    }
}
