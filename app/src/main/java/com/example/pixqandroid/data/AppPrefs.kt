package com.example.pixqandroid.data

import android.content.Context
import android.net.Uri
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec


object AppPrefs {
    private const val PREFS = "pixq_prefs"

    private const val KEY_ONBOARD_DONE = "onboard_done"
    private const val KEY_NAME = "name"
    private const val KEY_EMAIL = "email"
    private const val KEY_PHONE = "phone"
    private const val KEY_PIXQ_NUMBER = "pixq_number"
    private const val KEY_PROFILE_URI = "profile_uri"

    private const val KEY_APPEAR_OFFLINE = "appear_offline"
    private const val KEY_DISAPPEARING = "disappearing_messages"
    private const val KEY_NOTIFICATIONS = "notifications_enabled"

    private const val KEY_NIGHT_MODE = "night_mode_enabled"

    // App Lock
    private const val KEY_APP_LOCK_ENABLED = "app_lock_enabled"
    private const val KEY_APP_LOCK_PIN_HASH = "app_lock_pin_hash"
    private const val KEY_BIOMETRIC_ENABLED = "biometric_enabled"

    // Read Receipts
    private const val KEY_READ_RECEIPTS = "read_receipts_enabled"

    fun isOnboardingDone(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_ONBOARD_DONE, false)

    fun setOnboardingDone(context: Context, done: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_ONBOARD_DONE, done)
            .apply()
    }

    fun saveProfile(context: Context, name: String, email: String, phone: String) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val existingPixq = prefs.getString(KEY_PIXQ_NUMBER, null)
        val pixq = existingPixq ?: generatePixQNumber()

        prefs.edit()
            .putString(KEY_NAME, name.trim())
            .putString(KEY_EMAIL, email.trim())
            .putString(KEY_PHONE, phone.trim())
            .putString(KEY_PIXQ_NUMBER, pixq)
            .apply()
    }

    fun getName(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_NAME, "") ?: ""

    fun getEmail(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_EMAIL, "") ?: ""

    fun getPhone(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_PHONE, "") ?: ""

    fun getPixQNumber(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val existing = prefs.getString(KEY_PIXQ_NUMBER, null)
        if (!existing.isNullOrBlank()) return existing
        val created = generatePixQNumber()
        prefs.edit().putString(KEY_PIXQ_NUMBER, created).apply()
        return created
    }

    fun setPixQNumber(context: Context, pixqNumber: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_PIXQ_NUMBER, pixqNumber)
            .apply()
    }

    fun setProfilePhotoUri(context: Context, uri: Uri?) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_PROFILE_URI, uri?.toString())
            .apply()
    }

    fun getProfilePhotoUri(context: Context): Uri? {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_PROFILE_URI, null)
        return raw?.let { runCatching { Uri.parse(it) }.getOrNull() }
    }

    fun getAppearOffline(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_APPEAR_OFFLINE, false)

    fun setAppearOffline(context: Context, v: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_APPEAR_OFFLINE, v)
            .apply()
    }

    fun getDisappearingMessages(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_DISAPPEARING, false)

    fun setDisappearingMessages(context: Context, v: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_DISAPPEARING, v)
            .apply()
    }

    // ✅ NEW (additive)
    fun getNightModeEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_NIGHT_MODE, false)

    fun setNightModeEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_NIGHT_MODE, enabled)
            .apply()
    }

    fun getNotificationsEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_NOTIFICATIONS, true)

    fun setNotificationsEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_NOTIFICATIONS, enabled)
            .apply()
    }

    private const val KEY_HIDDEN_DASH_CHATS = "hidden_dash_chats"

    fun getHiddenDashboardChatIds(context: Context): Set<Int> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getStringSet(KEY_HIDDEN_DASH_CHATS, emptySet()) ?: emptySet()
        return raw.mapNotNull { it.toIntOrNull() }.toSet()
    }

    fun setHiddenDashboardChatIds(context: Context, ids: Set<Int>) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putStringSet(KEY_HIDDEN_DASH_CHATS, ids.map { it.toString() }.toSet())
            .apply()
    }

    // ── App Lock ──

    fun isAppLockEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_APP_LOCK_ENABLED, false)

    fun setAppLockEnabled(context: Context, v: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_APP_LOCK_ENABLED, v).apply()
    }

    fun getPinHash(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_APP_LOCK_PIN_HASH, "") ?: ""

    fun setPinHash(context: Context, hash: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_APP_LOCK_PIN_HASH, hash).apply()
    }

    fun isBiometricEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_BIOMETRIC_ENABLED, false)

    fun setBiometricEnabled(context: Context, v: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_BIOMETRIC_ENABLED, v).apply()
    }

    private const val PBKDF2_ITERATIONS = 10_000
    private const val KEY_LENGTH = 256
    private const val SALT_LENGTH = 16

    /**
     * Hash a PIN with PBKDF2 + random salt. Returns "salt:hash" hex string.
     */
    fun hashPin(pin: String): String {
        val salt = ByteArray(SALT_LENGTH).also { SecureRandom().nextBytes(it) }
        val hash = pbkdf2(pin, salt)
        val saltHex = salt.joinToString("") { "%02x".format(it) }
        val hashHex = hash.joinToString("") { "%02x".format(it) }
        return "$saltHex:$hashHex"
    }

    /**
     * Verify a PIN against a stored "salt:hash" string.
     */
    fun verifyPin(pin: String, stored: String): Boolean {
        if (stored.isBlank() || ':' !in stored) return false
        val parts = stored.split(":", limit = 2)
        if (parts.size != 2) return false
        val salt = parts[0].chunked(2).map { it.toInt(16).toByte() }.toByteArray()
        val expectedHash = parts[1]
        val actualHash = pbkdf2(pin, salt).joinToString("") { "%02x".format(it) }
        return actualHash == expectedHash
    }

    private fun pbkdf2(pin: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, PBKDF2_ITERATIONS, KEY_LENGTH)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        return factory.generateSecret(spec).encoded
    }

    // ── Read Receipts ──

    fun isReadReceiptsEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_READ_RECEIPTS, true)

    fun setReadReceiptsEnabled(context: Context, v: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_READ_RECEIPTS, v).apply()
    }

    private fun generatePixQNumber(): String {
        // Mix nanoTime + millis + SecureRandom to avoid emulator seed collisions
        val nano = System.nanoTime()
        val millis = System.currentTimeMillis()
        val rand = java.security.SecureRandom().nextLong()
        val mixed = kotlin.math.abs(nano xor millis xor rand) % 9_000_000L + 1_000_000L
        return "PXQ-$mixed"
    }
}
