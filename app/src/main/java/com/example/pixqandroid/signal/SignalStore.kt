package com.example.pixqandroid.signal

import android.content.Context
import android.content.SharedPreferences
import android.util.Base64

/**
 * Simple helper for storing small Signal-related blobs (keys, state) in SharedPreferences.
 * For a real app you may later move this to EncryptedSharedPreferences or the Android Keystore.
 */
class SignalStore(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("signal_store", Context.MODE_PRIVATE)

    fun putBytes(key: String, value: ByteArray) {
        prefs.edit().putString(key, Base64.encodeToString(value, Base64.NO_WRAP)).apply()
    }

    fun getBytes(key: String): ByteArray? {
        val stored = prefs.getString(key, null) ?: return null
        return Base64.decode(stored, Base64.NO_WRAP)
    }

    fun clear(key: String) {
        prefs.edit().remove(key).apply()
    }
}
