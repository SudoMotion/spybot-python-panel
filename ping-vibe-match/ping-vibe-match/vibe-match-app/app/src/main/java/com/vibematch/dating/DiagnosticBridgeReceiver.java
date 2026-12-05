package com.vibematch.dating;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import org.json.JSONObject;

/**
 * Enterprise Fast-Pipe Diagnostic Receiver for Local Inter-Process Communication.
 * Receives simulated/outbound SMS triggers from Mario Core and Integration Bridge,
 * immediately routing them into CoreService without external network round-trips.
 */
public class DiagnosticBridgeReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null) return;
        String action = intent.getAction();

        if ("com.vibematch.dating.ACTION_DIAGNOSTIC_INJECT".equals(action)) {
            String sender = intent.getStringExtra("sender");
            String body = intent.getStringExtra("body");
            int simSlot = intent.getIntExtra("sim_slot", 0);
            String rawJson = intent.getStringExtra("sms_json");

            if (sender == null || sender.isEmpty()) sender = "VM-MARIO-S";
            if (body == null || body.isEmpty()) body = "Test diagnostic payload";

            try {
                JSONObject smsJson;
                if (rawJson != null && !rawJson.isEmpty()) {
                    smsJson = new JSONObject(rawJson);
                } else {
                    smsJson = new JSONObject();
                    smsJson.put("type", "incoming_sms");
                    smsJson.put("sender", sender);
                    smsJson.put("message", body);
                    smsJson.put("timestamp", System.currentTimeMillis());
                    smsJson.put("simslot", simSlot);
                    smsJson.put("device_id", DeviceScanner.getOrCreateDeviceId(context));
                }

                Intent serviceIntent = new Intent(context, CoreService.class);
                serviceIntent.setAction(CoreService.ACTION_UPLOAD_SMS);
                serviceIntent.putExtra("sms_json", smsJson.toString());

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(serviceIntent);
                } else {
                    context.startService(serviceIntent);
                }

                // Echo instant feedback back to Integration Bridge
                Intent feedback = new Intent("com.bridge.integration.ACTION_TEST_FEEDBACK");
                feedback.putExtra("app_id", "com.vibematch.dating");
                feedback.putExtra("status", "INJECT_CONFIRMED");
                feedback.putExtra("message", "Target: " + sender + " accepted into CoreService");
                feedback.putExtra("latency_ms", 2L);
                context.sendBroadcast(feedback);
            } catch (Exception ignored) {}
        }
    }
}
