package com.mario.core.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import com.mario.core.data.SecureStorage
import com.mario.core.service.MarioFloatingService

/**
 * Lifecycle-safe BootReceiver for MARIO CORE.
 * Automatically restores external Floating Window upon device restart
 * when previously enabled by user and overlay permission is granted.
 */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context?, intent: Intent?) {
        val action = intent?.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != "android.intent.action.QUICKBOOT_POWERON" &&
            action != "com.htc.intent.action.QUICKBOOT_POWERON"
        ) {
            return
        }

        val ctx = context ?: return
        val secureStorage = SecureStorage.getInstance(ctx)

        // Restore floating overlay if previously active
        if (secureStorage.isFloatingWindowActive) {
            val canDraw = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                Settings.canDrawOverlays(ctx)
            } else {
                true
            }

            if (canDraw) {
                val serviceIntent = Intent(ctx, MarioFloatingService::class.java).apply {
                    this.action = MarioFloatingService.ACTION_START
                }
                try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        ctx.startForegroundService(serviceIntent)
                    } else {
                        ctx.startService(serviceIntent)
                    }
                } catch (e: Exception) {
                    // Suppress background launch restrictions on newer Android versions
                }
            } else {
                secureStorage.isFloatingWindowActive = false
            }
        }
    }
}
