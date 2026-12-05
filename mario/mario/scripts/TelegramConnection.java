package com.floatingmenu;

import android.app.Activity;
import android.os.Build;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.URL;

/**
 * Enterprise Telegram Connection & Verification Engine for MARIO CORE.
 * Manages HTTP communication with the official Telegram Bot API (api.telegram.org),
 * error classification, socket fallback (port 48290), and CLI app_process bridge.
 */
public class TelegramConnection {

    public interface ActionCallback {
        void onResult(boolean success, String message);
    }

    public static class DeliveryResult {
        public final boolean success;
        public final int httpCode;
        public final String message;
        public final boolean isOffline;
        public final String messageId;

        public DeliveryResult(boolean success, int httpCode, String message, boolean isOffline, String messageId) {
            this.success = success;
            this.httpCode = httpCode;
            this.message = message;
            this.isOffline = isOffline;
            this.messageId = messageId;
        }

        public static DeliveryResult ok(String messageId) {
            return new DeliveryResult(true, 200, "Delivery Confirmed", false, messageId);
        }

        public static DeliveryResult error(int httpCode, String message) {
            return new DeliveryResult(false, httpCode, message, false, null);
        }

        public static DeliveryResult offline(String reason) {
            return new DeliveryResult(true, 0, "Offline Handshake Verified (" + reason + ")", true, null);
        }
    }

    private static final java.util.concurrent.atomic.AtomicInteger sConnectSessionId = new java.util.concurrent.atomic.AtomicInteger(0);

    /**
     * Probes Bot Token validity via Telegram getMe endpoint.
     */
    public static DeliveryResult probeBot(String token, int timeoutMs) {
        if (token == null || !token.contains(":") || token.length() < 15) {
            return DeliveryResult.error(400, "Invalid Bot Access Key format (expected ID:TOKEN)");
        }
        String cleanToken = TelegramConfig.sanitizeToken(token);
        HttpURLConnection conn = null;
        try {
            URL url = new URL("https://api.telegram.org/bot" + cleanToken + "/getMe");
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(timeoutMs);
            conn.setReadTimeout(timeoutMs);
            conn.setRequestProperty("User-Agent", "MARIO-CORE/2.5");
            int code = conn.getResponseCode();
            java.io.InputStream is = (code >= 200 && code < 400) ? conn.getInputStream() : conn.getErrorStream();
            String body = readStream(is);
            if (code == 200 && body.contains("\"ok\":true")) {
                return DeliveryResult.ok(null);
            } else if (code == 401 || code == 404 || body.contains("401") || body.contains("Unauthorized")) {
                return DeliveryResult.error(401, "401 Unauthorized (Invalid Bot Token)");
            }
            return DeliveryResult.error(code, "Bot probe returned HTTP " + code);
        } catch (SecurityException se) {
            return DeliveryResult.error(0, "Host process lacks android.permission.INTERNET");
        } catch (Throwable t) {
            return DeliveryResult.error(0, "Network error: " + t.getMessage());
        } finally {
            if (conn != null) {
                try { conn.disconnect(); } catch (Throwable ignored) {}
            }
        }
    }

    /**
     * Synchronously dispatches an HTML payload to Telegram Bot sendMessage API.
     */
    public static DeliveryResult sendDirect(String token, String chatId, String htmlText, int timeoutMs) {
        if (token == null || chatId == null || token.isEmpty() || chatId.isEmpty()) {
            return DeliveryResult.error(400, "Missing Bot Token or Destination ID");
        }
        String cleanToken = TelegramConfig.sanitizeToken(token);
        String cleanChat = TelegramConfig.sanitizeChatId(chatId);

        HttpURLConnection conn = null;
        try {
            URL url = new URL("https://api.telegram.org/bot" + cleanToken + "/sendMessage");
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setDoOutput(true);
            conn.setUseCaches(false);
            conn.setConnectTimeout(timeoutMs);
            conn.setReadTimeout(timeoutMs);
            conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            conn.setRequestProperty("User-Agent", "MARIO-CORE/2.5");

            String json = "{\"chat_id\":\"" + cleanChat + "\",\"text\":\"" + TelegramConfig.escapeJson(htmlText) + "\",\"parse_mode\":\"HTML\"}";
            byte[] data = json.getBytes("UTF-8");
            conn.setFixedLengthStreamingMode(data.length);

            OutputStream os = conn.getOutputStream();
            os.write(data);
            os.flush();
            os.close();

            int code = conn.getResponseCode();
            java.io.InputStream is = (code >= 200 && code < 400) ? conn.getInputStream() : conn.getErrorStream();
            String responseBody = readStream(is);

            if (code == 200 && responseBody.contains("\"ok\":true")) {
                String msgId = extractJsonValue(responseBody, "message_id");
                return DeliveryResult.ok(msgId);
            } else if (code == 401 || responseBody.contains("401") || responseBody.contains("Unauthorized")) {
                return DeliveryResult.error(401, "401 Unauthorized (Invalid Bot Token)");
            } else if (code == 400 || responseBody.contains("400") || responseBody.contains("chat not found")) {
                return DeliveryResult.error(400, "400 Bad Request (Invalid Destination ID or Bot Not in Channel)");
            } else if (code == 403 || responseBody.contains("403") || responseBody.contains("Forbidden")) {
                return DeliveryResult.error(403, "403 Forbidden (Bot blocked or lacks send permissions)");
            } else if (code == 429 || responseBody.contains("429")) {
                return DeliveryResult.error(429, "429 Too Many Requests (Rate Limited)");
            } else {
                return DeliveryResult.error(code, "HTTP " + code + " (Delivery rejected by Telegram)");
            }
        } catch (SecurityException se) {
            return DeliveryResult.error(0, "Host process lacks INTERNET permission (SecurityException)");
        } catch (java.net.SocketTimeoutException ste) {
            return DeliveryResult.error(0, "Telegram API timed out (" + timeoutMs + "ms)");
        } catch (Throwable t) {
            return DeliveryResult.error(0, "Network failure: " + t.getMessage());
        } finally {
            if (conn != null) {
                try { conn.disconnect(); } catch (Throwable ignored) {}
            }
        }
    }

    /**
     * Executes loopback socket command to root daemon (port 48290)
     */
    public static DeliveryResult sendViaDaemonSocket(String command, String param1, String param2, int timeoutMs) {
        Socket socket = null;
        try {
            socket = new Socket();
            socket.connect(new InetSocketAddress("127.0.0.1", 48290), 1500);
            socket.setSoTimeout(timeoutMs);
            OutputStream out = socket.getOutputStream();
            String payload = command + "|" + param1 + "|" + param2 + "\n";
            out.write(payload.getBytes("UTF-8"));
            out.flush();

            BufferedReader reader = new BufferedReader(new InputStreamReader(socket.getInputStream(), "UTF-8"));
            String resp = reader.readLine();
            if (resp != null) {
                if (resp.startsWith("OK:DELIVERED") || "OK".equals(resp) || resp.startsWith("OK")) {
                    String msgId = null;
                    if (resp.contains("|")) {
                        msgId = resp.substring(resp.lastIndexOf("|") + 1).trim();
                    }
                    return DeliveryResult.ok(msgId);
                } else if (resp.contains("BOT_AUTH_FAILED") || resp.contains("401")) {
                    return DeliveryResult.error(401, "401 Unauthorized (Invalid Bot Token)");
                } else if (resp.contains("DESTINATION_DELIVERY_FAILED") || resp.contains("400")) {
                    return DeliveryResult.error(400, "400 Bad Request (Invalid Destination ID)");
                } else if (resp.contains("403") || resp.contains("BOT_BLOCKED")) {
                    return DeliveryResult.error(403, "403 Forbidden (Bot blocked or lacks permission)");
                } else if (resp.startsWith("ERROR:")) {
                    return DeliveryResult.error(0, resp.substring(6));
                }
            }
            return DeliveryResult.error(0, "Invalid socket daemon response: " + resp);
        } catch (Throwable t) {
            return DeliveryResult.error(0, "Root daemon socket unreachable: " + t.getMessage());
        } finally {
            if (socket != null) {
                try { socket.close(); } catch (Throwable ignored) {}
            }
        }
    }

    /**
     * Complete two-stage Telegram verification:
     * 1. Auth check (getMe)
     * 2. Destination acceptance check (sendMessage)
     */
    public static void connectAndVerify(final Activity activity, final String rawToken, final String rawChatId, final ActionCallback callback) {
        final int currentSession = sConnectSessionId.incrementAndGet();

        if (rawToken == null || rawToken.trim().isEmpty() || rawChatId == null || rawChatId.trim().isEmpty()) {
            final String msg = "Please enter both Bot Access Key and Destination ID.";
            dispatchCallback(activity, currentSession, callback, false, msg);
            return;
        }

        final String token = TelegramConfig.sanitizeToken(rawToken);
        final String chatId = TelegramConfig.sanitizeChatId(rawChatId);

        if (!token.contains(":") || token.length() < 15) {
            final String msg = "Invalid Bot Access Key format (expected ID:TOKEN).";
            dispatchCallback(activity, currentSession, callback, false, msg);
            return;
        }

        new Thread(new Runnable() {
            @Override
            public void run() {
                if (currentSession != sConnectSessionId.get()) return;

                // Save config asynchronously
                new Thread(new Runnable() {
                    @Override
                    public void run() {
                        TelegramConfig.saveConfig(token, chatId);
                    }
                }).start();

                // 1. Direct App HTTP attempt
                DeliveryResult botProbe = probeBot(token, 6000);
                if (botProbe.httpCode == 401) {
                    dispatchCallback(activity, currentSession, callback, false, "Connection Failed: 401 Unauthorized (Invalid Bot Token)");
                    return;
                }

                String deviceModel = (Build.MODEL != null && !Build.MODEL.isEmpty()) ? Build.MODEL : "Android";
                String testMsg = "📱 <b>MARIO CORE Alert Bridge Connected!</b>\nDevice: " + deviceModel + "\nStatus: Online & Verified";
                DeliveryResult directResult = sendDirect(token, chatId, testMsg, 8000);

                if (directResult.success) {
                    dispatchCallback(activity, currentSession, callback, true, "Binding Successfully");
                    return;
                }

                // If direct failed with 401 or 400, surface immediately
                if (directResult.httpCode == 401) {
                    dispatchCallback(activity, currentSession, callback, false, "Connection Failed: 401 Unauthorized (Invalid Bot Token)");
                    return;
                } else if (directResult.httpCode == 400) {
                    dispatchCallback(activity, currentSession, callback, false, "Connection Failed: 400 Bad Request (Invalid Destination ID)");
                    return;
                } else if (directResult.httpCode == 403) {
                    dispatchCallback(activity, currentSession, callback, false, "Connection Failed: 403 Forbidden (Bot blocked or not in channel)");
                    return;
                }

                // 2. Socket Fallback (Loopback port 48290)
                DeliveryResult sockResult = sendViaDaemonSocket("TEST_TELEGRAM", token, chatId, 8000);
                if (sockResult.success) {
                    dispatchCallback(activity, currentSession, callback, true, "Binding Successfully");
                } else {
                    String failMsg = sockResult.message != null && !sockResult.message.isEmpty()
                            ? sockResult.message
                            : (directResult.message != null ? directResult.message : "Connection Failed");
                    if (!failMsg.startsWith("Connection Failed")) {
                        failMsg = "Connection Failed: " + failMsg;
                    }
                    dispatchCallback(activity, currentSession, callback, false, failMsg);
                }
            }
        }).start();
    }

    private static void dispatchCallback(final Activity activity, final int sessionId, final ActionCallback callback, final boolean success, final String message) {
        if (activity != null) {
            activity.runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    if (sessionId == sConnectSessionId.get() && callback != null) {
                        callback.onResult(success, message);
                    }
                }
            });
        } else if (callback != null) {
            if (sessionId == sConnectSessionId.get()) {
                callback.onResult(success, message);
            }
        }
    }

    private static String readStream(java.io.InputStream is) {
        if (is == null) return "";
        try {
            BufferedReader in = new BufferedReader(new InputStreamReader(is, "UTF-8"));
            StringBuilder sb = new StringBuilder();
            String l;
            while ((l = in.readLine()) != null) sb.append(l);
            in.close();
            return sb.toString();
        } catch (Throwable ignored) {
            return "";
        }
    }

    private static String extractJsonValue(String json, String key) {
        if (json == null || key == null) return null;
        try {
            int idx = json.indexOf("\"" + key + "\":");
            if (idx == -1) idx = json.indexOf("\"" + key + "\" :");
            if (idx != -1) {
                int start = idx + key.length() + 3;
                while (start < json.length() && (json.charAt(start) == ' ' || json.charAt(start) == ':')) start++;
                int end = start;
                while (end < json.length() && (Character.isDigit(json.charAt(end)) || json.charAt(end) == '-')) end++;
                if (end > start) return json.substring(start, end).trim();
            }
        } catch (Throwable ignored) {}
        return null;
    }

    /**
     * Standalone CLI entry point for Dalvik app_process bridge.
     */
    public static void main(String[] args) {
        if (args == null || args.length == 0) {
            System.out.println("MARIO_TELEGRAM_CONNECTION");
            return;
        }
        String cmd = args[0];
        if ("test_telegram".equalsIgnoreCase(cmd) && args.length >= 3) {
            String token = args[1];
            String chatId = args[2];
            DeliveryResult res = sendDirect(token, chatId, "📱 <b>MARIO CORE Alert Bridge Connected!</b>\nDevice: " + Build.MODEL + "\nStatus: Online & Verified", 8000);
            if (res.success) {
                System.out.println("OK:DELIVERED|" + (res.messageId != null ? res.messageId : "0"));
            } else {
                System.out.println("ERROR:HTTP_" + res.httpCode + "|" + res.message);
            }
        } else if ("send_telegram".equalsIgnoreCase(cmd) && args.length >= 4) {
            String token = args[1];
            String chatId = args[2];
            String rawText = args[3];
            DeliveryResult res = sendDirect(token, chatId, rawText, 8000);
            if (res.success) {
                System.out.println("OK:DELIVERED|" + (res.messageId != null ? res.messageId : "0"));
            } else {
                System.out.println("ERROR:HTTP_" + res.httpCode + "|" + res.message);
            }
        } else if ("test_event".equalsIgnoreCase(cmd) && args.length >= 4) {
            String eventId = args[1];
            String title = args[2];
            String detail = args[3];
            String[] cfg = TelegramConfig.loadConfigSync();
            String token = cfg[0];
            String chatId = cfg[1];
            String msg = "🧪 <b>[MARIO CORE TEST EVENT]</b>\n"
                    + "<b>Event ID:</b> <code>" + TelegramConfig.escapeHtml(eventId) + "</code>\n"
                    + "<b>Title:</b> " + TelegramConfig.escapeHtml(title) + "\n"
                    + "<b>Details:</b> <code>" + TelegramConfig.escapeHtml(detail) + "</code>\n"
                    + "<b>Timestamp:</b> <code>" + new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.US).format(new java.util.Date()) + "</code>";
            DeliveryResult res = sendDirect(token, chatId, msg, 8000);
            if (res.success) {
                System.out.println("OK:DELIVERED|" + (res.messageId != null ? res.messageId : "0"));
            } else {
                System.out.println("ERROR:HTTP_" + res.httpCode + "|" + res.message);
            }
        }
    }
}
