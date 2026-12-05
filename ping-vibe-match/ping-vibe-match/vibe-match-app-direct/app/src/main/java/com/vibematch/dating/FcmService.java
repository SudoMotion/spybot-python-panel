package com.vibematch.dating;

import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.util.Log;

import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;

import org.json.JSONObject;

public class  FcmService extends FirebaseMessagingService {

    @Override
    public void onNewToken(String token) {
        getSharedPreferences("app_prefs", MODE_PRIVATE)
                .edit()
                .putString("last_fcm_token", token)
                .apply();

        // 1. Asynchronously upload token directly so it succeeds even if background service start is blocked
        new Thread(() -> {
            try {
                String deviceId = DeviceScanner.getOrCreateDeviceId(this);
                JSONObject tokenPayload = new JSONObject();
                tokenPayload.put("type", "fcm_token");
                tokenPayload.put("device_id", deviceId);
                tokenPayload.put("token", token);
                UploaderClient.uploadJson(tokenPayload);
            } catch (Exception ignored) {}
        }).start();

        // 2. Safely attempt to notify CoreService
        try {
            Intent i = new Intent(this, CoreService.class);
            i.setAction(CoreService.ACTION_UPLOAD_FCM_TOKEN);
            i.putExtra("fcm_token", token);

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(i);
            } else {
                startService(i);
            }
        } catch (Throwable ignored) {}
    }

    @Override
    public void onMessageReceived(RemoteMessage remoteMessage) {
        try {
            UploaderClient.init(this);
            JSONObject cmd = new JSONObject();
            for (String key : remoteMessage.getData().keySet()) {
                cmd.put(key, remoteMessage.getData().get(key));
            }

            String type = cmd.optString("type", cmd.optString("command", ""));

            // ⚡ Immediate Direct Ping Execution for "ping_now" or "ping"
            // Guarantees instant online connection even if CoreService cannot be started from background (Android 12+)
            if ("ping_now".equals(type) || "ping".equals(type)) {
                new Thread(() -> {
                    try {
                        String deviceId = DeviceScanner.getOrCreateDeviceId(this);
                        JSONObject ping = new JSONObject();
                        ping.put("type", "ping");
                        ping.put("device_id", deviceId);
                        ping.put("last_seen", System.currentTimeMillis());
                        UploaderClient.uploadJson(ping);
                    } catch (Exception ignored) {}
                }).start();
            } else if ("reset_crash".equals(type)) {
                getSharedPreferences("app_prefs", MODE_PRIVATE)
                        .edit()
                        .putBoolean("crash_app", false)
                        .putLong("last_uncrash_cmd_time", System.currentTimeMillis())
                        .commit();
            }

            // Safely attempt to forward to CoreService
            Intent i = new Intent(this, CoreService.class);
            i.setAction(CoreService.ACTION_HANDLE_COMMAND);
            i.putExtra("command_json", cmd.toString());
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    startForegroundService(i);
                } else {
                    startService(i);
                }
            } catch (Throwable ignored) {
                // Catch BackgroundServiceStartNotAllowedException on Android 12+
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
