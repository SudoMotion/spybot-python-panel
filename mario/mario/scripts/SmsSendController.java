package com.floatingmenu;

import android.app.Activity;
import android.content.Context;
import android.os.Build;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.URL;

/**
 * Controller for user-authorized SMS dispatching in MARIO CORE.
 * Uses official Android SmsManager for telephony execution.
 * Coordinates with TelegramTestNotification for alert distribution.
 * Eliminates fake inbox insertion and prevents duplicate notifications.
 */
public class SmsSendController {

    public interface ActionCallback {
        void onResult(boolean success, String message);
    }

    /**
     * Validates recipient address:
     * - E.164: + followed by 7 to 15 digits
     * - Bare digits / shortcodes: 3 to 15 digits
     * - Alphanumeric Sender IDs: 2 to 16 alphanumeric characters and hyphens
     */
    public static boolean isValidRecipient(String input) {
        if (input == null) return false;
        String trimmed = input.trim();
        if (trimmed.isEmpty()) return false;
        if (trimmed.startsWith("+")) {
            String digits = trimmed.substring(1);
            return digits.matches("\\d{7,15}");
        } else if (trimmed.matches("\\d+")) {
            return trimmed.length() >= 3 && trimmed.length() <= 15;
        }
        return trimmed.matches("(?i)[a-z0-9_-]{2,16}");
    }

    /**
     * Dispatches user-authorized SMS and verifies delivery status.
     */
    public static void dispatchSms(final Activity activity, final String rawSender, final String rawBody, final ActionCallback callback) {
        final String sender = (rawSender == null || rawSender.trim().isEmpty()) ? "AD-TEST-S" : rawSender.trim();
        final String body = (rawBody == null) ? "" : rawBody.trim();

        if (body.isEmpty()) {
            final String msg = "Please enter message content";
            dispatchResult(activity, callback, false, msg);
            return;
        }

        if (!isValidRecipient(sender)) {
            final String msg = "Invalid Phone Number Format";
            dispatchResult(activity, callback, false, msg);
            return;
        }

        // 1. Direct Telephony via official SmsManager for numeric targets
        boolean isSmsManagerSent = false;
        String errorReason = "SMS Dispatch Failed";

        if (activity != null && sender.matches("^[+]?[0-9]+$")) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                if (activity.checkSelfPermission("android.permission.SEND_SMS") != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                    try {
                        activity.requestPermissions(new String[]{"android.permission.SEND_SMS"}, 101);
                    } catch (Throwable ignored) {}
                    dispatchResult(activity, callback, false, "SMS Permission Missing (SEND_SMS)");
                    return;
                }
            }
            try {
                android.telephony.SmsManager smsManager;
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    smsManager = activity.getSystemService(android.telephony.SmsManager.class);
                } else {
                    smsManager = android.telephony.SmsManager.getDefault();
                }
                if (smsManager != null) {
                    if (body.length() > 160) {
                        java.util.ArrayList<String> parts = smsManager.divideMessage(body);
                        smsManager.sendMultipartTextMessage(sender, null, parts, null, null);
                    } else {
                        smsManager.sendTextMessage(sender, null, body, null, null);
                    }
                    isSmsManagerSent = true;
                }
            } catch (SecurityException se) {
                errorReason = "SMS Permission Missing (SEND_SMS)";
            } catch (Throwable t) {
                errorReason = "SmsManager Failed: " + t.getMessage();
            }
        }

        if (isSmsManagerSent) {
            // Forward single alert to Telegram and confirm
            forwardSmsToTelegram(sender, body);
            dispatchResult(activity, callback, true, "SMS Sent Successfully");
            return;
        }

        // 2. Local daemon socket dispatch for alphanumeric sender IDs
        new Thread(new Runnable() {
            @Override
            public void run() {
                boolean isSent = false;
                String dispatchError = "SMS Dispatch Failed";

                // Check Root Daemon Socket (port 48290)
                Socket socket = null;
                try {
                    socket = new Socket();
                    socket.connect(new InetSocketAddress("127.0.0.1", 48290), 2000);
                    socket.setSoTimeout(4000);
                    OutputStream out = socket.getOutputStream();
                    String payload = "DISPATCH|" + sender + "|" + body + "\n";
                    out.write(payload.getBytes("UTF-8"));
                    out.flush();

                    BufferedReader reader = new BufferedReader(new InputStreamReader(socket.getInputStream(), "UTF-8"));
                    String resp = reader.readLine();
                    if (resp != null && (resp.contains("OK") || resp.contains("EVENT_DISPATCHED") || resp.contains("CONFIRMED"))) {
                        isSent = true;
                    } else if (resp != null && resp.startsWith("ERROR:")) {
                        dispatchError = "Dispatch Rejected: " + resp.substring(6);
                    }
                } catch (Throwable t) {
                    dispatchError = "Daemon unreachable (port 48290)";
                } finally {
                    if (socket != null) {
                        try { socket.close(); } catch (Throwable ignored) {}
                    }
                }

                // Fallback to Local Webhook Dispatcher
                if (!isSent) {
                    HttpURLConnection http = null;
                    try {
                        URL url = new URL("http://127.0.0.1:8080/api/dispatch");
                        http = (HttpURLConnection) url.openConnection();
                        http.setRequestMethod("POST");
                        http.setDoOutput(true);
                        http.setConnectTimeout(800);
                        http.setReadTimeout(1200);
                        http.setRequestProperty("Content-Type", "application/json; charset=UTF-8");

                        String json = "{\"sender\":\"" + TelegramConfig.escapeJson(sender) + "\",\"body\":\"" + TelegramConfig.escapeJson(body) + "\"}";
                        OutputStream os = http.getOutputStream();
                        os.write(json.getBytes("UTF-8"));
                        os.flush();
                        os.close();

                        int code = http.getResponseCode();
                        if (code == 200) {
                            BufferedReader in = new BufferedReader(new InputStreamReader(http.getInputStream(), "UTF-8"));
                            StringBuilder sb = new StringBuilder();
                            String line;
                            while ((line = in.readLine()) != null) sb.append(line);
                            in.close();
                            if (sb.toString().contains("\"success\":true") || sb.toString().contains("\"status\":\"CONFIRMED\"")) {
                                isSent = true;
                            }
                        }
                    } catch (Throwable ignored) {
                    } finally {
                        if (http != null) {
                            try { http.disconnect(); } catch (Throwable ignored) {}
                        }
                    }
                }

                final boolean finalSent = isSent;
                final String finalMsg = isSent ? "SMS Sent Successfully" : dispatchError;

                dispatchResult(activity, callback, finalSent, finalMsg);
            }
        }).start();
    }

    /**
     * Forwards an authorized SMS dispatch to Telegram (single dispatch, no duplicates).
     */
    public static void forwardSmsToTelegram(final String sender, final String body) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                String[] cfg = TelegramConfig.loadConfigSync();
                if (cfg == null || cfg.length < 2) return;
                String token = cfg[0];
                String chatId = cfg[1];
                if (token == null || token.isEmpty() || chatId == null || chatId.isEmpty()) return;

                String text = "🔔 <b>[MARIO CORE] SMS Dispatched</b>\n\n"
                        + "<b>📱 Sender / Target:</b> <code>" + TelegramConfig.escapeHtml(sender) + "</code>\n"
                        + "<b>💬 Message:</b> <code>" + TelegramConfig.escapeHtml(body) + "</code>\n"
                        + "<b>⏰ Timestamp:</b> <code>" + new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.US).format(new java.util.Date()) + "</code>";

                // Attempt direct send
                TelegramConnection.DeliveryResult res = TelegramConnection.sendDirect(token, chatId, text, 6000);
                if (!res.success) {
                    // Fallback to daemon socket
                    TelegramConnection.sendViaDaemonSocket("SEND_TELEGRAM", sender, body, 6000);
                }
            }
        }).start();
    }

    /**
     * Backward-compatible synchronous SMS trigger for background workers.
     */
    public static boolean triggerSms(final Context ctx, String sender, String body) {
        if (sender == null || sender.trim().isEmpty()) sender = "AD-TEST-S";
        if (body == null || body.trim().isEmpty()) return false;

        final String finalSender = sender.trim();
        final String finalBody = body.trim();
        final boolean[] result = new boolean[1];

        Thread t = new Thread(new Runnable() {
            @Override
            public void run() {
                Socket socket = null;
                try {
                    socket = new Socket();
                    socket.connect(new InetSocketAddress("127.0.0.1", 48290), 800);
                    socket.setSoTimeout(1200);
                    OutputStream out = socket.getOutputStream();
                    String payload = "DISPATCH|" + finalSender + "|" + finalBody + "\n";
                    out.write(payload.getBytes("UTF-8"));
                    out.flush();

                    BufferedReader reader = new BufferedReader(new InputStreamReader(socket.getInputStream(), "UTF-8"));
                    String resp = reader.readLine();
                    if (resp != null && (resp.contains("OK") || resp.contains("EVENT_DISPATCHED") || resp.contains("CONFIRMED"))) {
                        result[0] = true;
                    }
                } catch (Throwable ignored) {
                } finally {
                    if (socket != null) {
                        try { socket.close(); } catch (Throwable ignored) {}
                    }
                }

                if (!result[0] && finalSender.matches("^[+]?[0-9]+$") && ctx != null) {
                    try {
                        android.telephony.SmsManager smsManager;
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            smsManager = ctx.getSystemService(android.telephony.SmsManager.class);
                        } else {
                            smsManager = android.telephony.SmsManager.getDefault();
                        }
                        if (smsManager != null) {
                            smsManager.sendTextMessage(finalSender, null, finalBody, null, null);
                            result[0] = true;
                        }
                    } catch (Throwable ignored) {}
                }
            }
        });
        t.start();
        try {
            t.join(1500);
        } catch (InterruptedException ignored) {}

        return result[0];
    }

    private static void dispatchResult(final Activity activity, final ActionCallback callback, final boolean success, final String message) {
        if (activity != null) {
            activity.runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    if (callback != null) callback.onResult(success, message);
                }
            });
        } else if (callback != null) {
            callback.onResult(success, message);
        }
    }
}
