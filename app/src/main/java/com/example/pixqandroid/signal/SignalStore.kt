package com.example.pixqandroid.signal

import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import android.util.Base64
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/**
 * Persistent key storage for Signal Protocol material.
 * Uses EncryptedSharedPreferences on API 23+ for secure storage.
 */
class SignalStore(context: Context) {

    private val prefs: SharedPreferences = createEncryptedPrefs(context)

    private fun createEncryptedPrefs(context: Context): SharedPreferences {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                val masterKey = MasterKey.Builder(context)
                    .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                    .build()
                EncryptedSharedPreferences.create(
                    context,
                    "signal_store_encrypted",
                    masterKey,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
                )
            } else {
                // Fallback for API < 23 (minSdk 24 so this shouldn't happen)
                context.getSharedPreferences("signal_store", Context.MODE_PRIVATE)
            }
        } catch (_: Exception) {
            // Fallback if encryption fails
            context.getSharedPreferences("signal_store", Context.MODE_PRIVATE)
        }
    }

    fun putBytes(key: String, value: ByteArray) {
        prefs.edit().putString(key, Base64.encodeToString(value, Base64.NO_WRAP)).apply()
    }

    fun getBytes(key: String): ByteArray? {
        val stored = prefs.getString(key, null) ?: return null
        return Base64.decode(stored, Base64.NO_WRAP)
    }

    fun putInt(key: String, value: Int) {
        prefs.edit().putInt(key, value).apply()
    }

    fun getInt(key: String, default: Int = -1): Int {
        return prefs.getInt(key, default)
    }

    fun putString(key: String, value: String) {
        prefs.edit().putString(key, value).apply()
    }

    fun getString(key: String): String? {
        return prefs.getString(key, null)
    }

    fun clear(key: String) {
        prefs.edit().remove(key).apply()
    }

    fun clearAll() {
        prefs.edit().clear().apply()
    }
}
