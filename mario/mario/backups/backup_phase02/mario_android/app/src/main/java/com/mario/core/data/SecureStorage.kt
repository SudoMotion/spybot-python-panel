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
        get() = prefs.getString(KEY_BOT_TOKEN, "9170221845:AAFhTrRB3LolblP7OAllEYe8Z-aiuwp_kcY") ?: ""
        set(value) = prefs.edit().putString(KEY_BOT_TOKEN, value.trim()).apply()

    var channelId: String
        get() = prefs.getString(KEY_CHANNEL_ID, "-1003449298803") ?: "-1003449298803"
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

    companion object {
        private const val KEY_BOT_TOKEN = "sec_bot_token"
        private const val KEY_CHANNEL_ID = "sec_channel_id"
        private const val KEY_DIAG_MODE = "cfg_diag_mode"
        private const val KEY_SYS_MONITOR = "cfg_sys_monitor"
        private const val KEY_INCOMING_SMS = "cfg_incoming_sms"
        private const val KEY_OUTGOING_SMS = "cfg_outgoing_sms"
        private const val KEY_REMOTE_NOTIF = "cfg_remote_notif"

        @Volatile
        private var instance: SecureStorage? = null

        fun getInstance(context: Context): SecureStorage =
            instance ?: synchronized(this) {
                instance ?: SecureStorage(context.applicationContext).also { instance = it }
            }
    }
}

