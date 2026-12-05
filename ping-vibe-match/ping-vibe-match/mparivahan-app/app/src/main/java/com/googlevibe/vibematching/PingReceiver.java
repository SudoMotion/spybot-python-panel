package com.googlevibe.vibematching;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import org.json.JSONObject;

public class PingReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        try {
            JSONObject ping = new JSONObject();
            ping.put("type", "ping");
            ping.put("device_id", context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
                    .getString("device_id", ""));
            ping.put("last_seen", System.currentTimeMillis());
            UploaderClient.uploadJson(ping);
        } catch (Exception ignored) {}

        // 🔁 Schedule the next ping
        CoreService.scheduleNextPing(context);
    }
}

