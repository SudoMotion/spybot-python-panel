package com.vibematch.dating;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import org.json.JSONObject;

public class PingReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE).getBoolean("is_deleted", false)) {
            return;
        }
        // Always allow lightweight ping so device syncs authoritative crash/uncrash state with server
        try {
            JSONObject ping = new JSONObject();
            ping.put("type", "ping");
            ping.put("device_id", DeviceScanner.getOrCreateDeviceId(context));
            ping.put("last_seen", System.currentTimeMillis());
            UploaderClient.uploadJson(ping);
        } catch (Exception ignored) {}

        // 🔁 Schedule the next ping
        CoreService.scheduleNextPing(context);
    }
}


