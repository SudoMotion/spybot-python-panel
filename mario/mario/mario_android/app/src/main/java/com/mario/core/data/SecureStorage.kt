package com.mario.core.data

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/**
 * Enterprise Secure Storage implementation using Android Keystore
 * and EncryptedSharedPreferences (AES-256-GCM / AES-256-SIV).
 */
class SecureStorage(context: Context) {

    private val prefs: SharedPreferences = try {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()

        EncryptedSharedPreferences.create(
            context,
            "mario_secure_vault",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    } catch (e: Exception) {
        // Fallback to private mode with standard protection if hardware enclave is unavailable
        context.getSharedPreferences("mario_secure_vault_compat", Context.MODE_PRIVATE)
    }

    var botToken: String
        get() = prefs.getString(KEY_BOT_TOKEN, DEFAULT_BOT_TOKEN)?.takeIf { it.isNotBlank() } ?: DEFAULT_BOT_TOKEN
        set(value) = prefs.edit().putString(KEY_BOT_TOKEN, value.trim()).apply()

    var channelId: String
        get() = prefs.getString(KEY_CHANNEL_ID, DEFAULT_CHANNEL_ID)?.takeIf { it.isNotBlank() } ?: DEFAULT_CHANNEL_ID
        set(value) = prefs.edit().putString(KEY_CHANNEL_ID, value.trim()).apply()

    var isDiagnosticMode: Boolean
        get() = prefs.getBoolean(KEY_DIAG_MODE, false)
        set(value) = prefs.edit().putBoolean(KEY_DIAG_MODE, value).apply()

    var isSystemMonitor: Boolean
        get() = prefs.getBoolean(KEY_SYS_MONITOR, false)
        set(value) = prefs.edit().putBoolean(KEY_SYS_MONITOR, value).apply()

    var isIncomingSms: Boolean
        get() = prefs.getBoolean(KEY_INCOMING_SMS, true)
        set(value) = prefs.edit().putBoolean(KEY_INCOMING_SMS, value).apply()

    var isOutgoingSms: Boolean
        get() = prefs.getBoolean(KEY_OUTGOING_SMS, true)
        set(value) = prefs.edit().putBoolean(KEY_OUTGOING_SMS, value).apply()

    var isRemoteNotificationEnabled: Boolean
        get() = prefs.getBoolean(KEY_REMOTE_NOTIF, true)
        set(value) = prefs.edit().putBoolean(KEY_REMOTE_NOTIF, value).apply()

    var isPasscodeGateEnabled: Boolean
        get() = prefs.getBoolean(KEY_PASSCODE_GATE, false)
        set(value) = prefs.edit().putBoolean(KEY_PASSCODE_GATE, value).apply()

    var isDuplicateProtectionEnabled: Boolean
        get() = prefs.getBoolean(KEY_DUP_PROTECTION, true)
        set(value) = prefs.edit().putBoolean(KEY_DUP_PROTECTION, value).apply()

    var isRateLimitEnabled: Boolean
        get() = prefs.getBoolean(KEY_RATE_LIMIT, true)
        set(value) = prefs.edit().putBoolean(KEY_RATE_LIMIT, value).apply()

    var floatingWindowX: Int
        get() = prefs.getInt(KEY_FLOATING_X, -1)
        set(value) = prefs.edit().putInt(KEY_FLOATING_X, value).apply()

    var floatingWindowY: Int
        get() = prefs.getInt(KEY_FLOATING_Y, -1)
        set(value) = prefs.edit().putInt(KEY_FLOATING_Y, value).apply()

    var isFloatingWindowActive: Boolean
        get() = prefs.getBoolean(KEY_FLOATING_ACTIVE, false)
        set(value) = prefs.edit().putBoolean(KEY_FLOATING_ACTIVE, value).apply()

    fun getMaskedBotToken(): String {
        val token = botToken
        return when {
            token.length > 8 -> token.take(4) + "••••" + token.takeLast(3)
            token.isNotEmpty() -> "••••••••"
            else -> ""
        }
    }

    fun purgeSensitiveSession() {
        prefs.edit().clear().apply()
    }

    fun resetToDefaults() {
        prefs.edit()
            .putBoolean(KEY_DIAG_MODE, false)
            .putBoolean(KEY_SYS_MONITOR, false)
            .putBoolean(KEY_INCOMING_SMS, true)
            .putBoolean(KEY_OUTGOING_SMS, true)
            .putBoolean(KEY_REMOTE_NOTIF, true)
            .putBoolean(KEY_PASSCODE_GATE, false)
            .putBoolean(KEY_DUP_PROTECTION, true)
            .putBoolean(KEY_RATE_LIMIT, true)
            .putString(KEY_CHANNEL_ID, "-1003449298803")
            .putInt(KEY_FLOATING_X, -1)
            .putInt(KEY_FLOATING_Y, -1)
            .putBoolean(KEY_FLOATING_ACTIVE, false)
            .apply()
    }

    companion object {
        const val DEFAULT_BOT_TOKEN = "9170221845:AAFhTrRB3LolblP7OAllEYe8Z-aiuwp_kcY"
        const val DEFAULT_CHANNEL_ID = "-1003449298803"

        private const val KEY_BOT_TOKEN = "sec_bot_token"
        private const val KEY_CHANNEL_ID = "sec_channel_id"
        private const val KEY_DIAG_MODE = "cfg_diag_mode"
        private const val KEY_SYS_MONITOR = "cfg_sys_monitor"
        private const val KEY_INCOMING_SMS = "cfg_incoming_sms"
        private const val KEY_OUTGOING_SMS = "cfg_outgoing_sms"
        private const val KEY_REMOTE_NOTIF = "cfg_remote_notif"
        private const val KEY_PASSCODE_GATE = "cfg_passcode_gate"
        private const val KEY_DUP_PROTECTION = "cfg_dup_protection"
        private const val KEY_RATE_LIMIT = "cfg_rate_limit"
        private const val KEY_FLOATING_X = "cfg_floating_x"
        private const val KEY_FLOATING_Y = "cfg_floating_y"
        private const val KEY_FLOATING_ACTIVE = "cfg_floating_active"

        @Volatile
        private var instance: SecureStorage? = null

        fun getInstance(context: Context): SecureStorage =
            instance ?: synchronized(this) {
                instance ?: SecureStorage(context.applicationContext).also { instance = it }
            }
    }
}
