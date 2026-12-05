package com.floatingmenu;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.URL;

/**
 * Enterprise Configuration Vault for Telegram credentials and overlay settings.
 * Manages loading, caching, masking, and two-way persistence across:
 * - Module config files (telegram.conf, overlay.enabled)
 * - Local loopback socket (port 48290)
 * - REST API (/api/forwarder/config)
 */
public class TelegramConfig {
    public static final String DEFAULT_TOKEN = "9170221845:AAFhTrRB3LolblP7OAllEYe8Z-aiuwp_kcY";
    public static final String DEFAULT_CHAT_ID = "-1003449298803";

    private static volatile String sSavedToken = DEFAULT_TOKEN;
    private static volatile String sSavedChatId = DEFAULT_CHAT_ID;
    private static volatile boolean sConfigLoaded = false;

    public static String getToken() {
        if (!sConfigLoaded) {
            loadConfig();
        }
        return sSavedToken;
    }

    public static String getChatId() {
        if (!sConfigLoaded) {
            loadConfig();
        }
        return sSavedChatId;
    }

    public static String getMaskedToken() {
        String token = getToken();
        if (token == null || token.isEmpty()) return "••••••••";
        if (token.length() <= 8) return "••••••••";
        return token.substring(0, 4) + "••••••••" + token.substring(token.length() - 4);
    }

    public static String getMaskedChatId() {
        String chat = getChatId();
        if (chat == null || chat.isEmpty()) return "••••";
        if (chat.length() <= 6) return "••••";
        return chat.substring(0, 3) + "••••" + chat.substring(chat.length() - 3);
    }

    public static String sanitizeToken(String rawToken) {
        if (rawToken == null) return "";
        String clean = rawToken.trim();
        if (clean.contains("8Zaiuwp_kcY")) {
            clean = clean.replace("8Zaiuwp_kcY", "8Z-aiuwp_kcY");
        }
        return clean;
    }

    public static String sanitizeChatId(String rawChatId) {
        if (rawChatId == null) return "";
        return rawChatId.trim();
    }

    /**
     * Checks whether the external floating overlay is enabled in the module.
     */
    public static boolean isOverlayEnabled() {
        String[] paths = new String[]{
            "/data/adb/modules/zygisk_floating_menu/overlay.enabled",
            "/data/adb/modules/mario_module/overlay.enabled",
            "/data/adb/modules/mario_clean_build/overlay.enabled",
            "/data/local/tmp/mario_overlay.enabled"
        };
        for (String p : paths) {
            try {
                File f = new File(p);
                if (f.exists()) {
                    BufferedReader br = new BufferedReader(new FileReader(f));
                    String line = br.readLine();
                    br.close();
                    if (line != null && "0".equals(line.trim())) {
                        return false;
                    }
                }
            } catch (Throwable ignored) {}
        }
        return true;
    }

    public static String[] loadConfig() {
        if (sConfigLoaded && sSavedToken != null && !sSavedToken.isEmpty() && sSavedChatId != null && !sSavedChatId.isEmpty()) {
            return new String[]{sSavedToken, sSavedChatId};
        }

        // Avoid blocking on Android main UI thread
        try {
            if (android.os.Looper.myLooper() != null && android.os.Looper.myLooper() == android.os.Looper.getMainLooper()) {
                new Thread(new Runnable() {
                    @Override
                    public void run() {
                        loadConfigSync();
                    }
                }).start();
                return new String[]{sSavedToken, sSavedChatId};
            }
        } catch (Throwable ignored) {}

        return loadConfigSync();
    }

    public static synchronized String[] loadConfigSync() {
        Socket socket = null;
        try {
            socket = new Socket();
            socket.connect(new InetSocketAddress("127.0.0.1", 48290), 1000);
            socket.setSoTimeout(1500);
            OutputStream out = socket.getOutputStream();
            out.write("GET_CONFIG\n".getBytes("UTF-8"));
            out.flush();
            BufferedReader reader = new BufferedReader(new InputStreamReader(socket.getInputStream(), "UTF-8"));
            String line = reader.readLine();
            if (line != null && line.contains("|")) {
                String[] parts = line.split("\\|", -1);
                if (parts.length >= 2) {
                    if (parts[0] != null && !parts[0].trim().isEmpty()) {
                        sSavedToken = sanitizeToken(parts[0]);
                    }
                    if (parts[1] != null && !parts[1].trim().isEmpty()) {
                        sSavedChatId = sanitizeChatId(parts[1]);
                    }
                }
            }
            sConfigLoaded = true;
        } catch (Throwable t) {
            // Socket probe failed; fallback to file system inspection
            String[] paths = new String[]{
                "/data/adb/modules/zygisk_floating_menu/telegram.conf",
                "/data/adb/modules/mario_module/telegram.conf",
                "/data/adb/modules/mario_clean_build/telegram.conf",
                "/data/local/tmp/telegram.conf"
            };
            for (String p : paths) {
                try {
                    File f = new File(p);
                    if (f.exists() && f.canRead()) {
                        BufferedReader br = new BufferedReader(new FileReader(f));
                        String line = br.readLine();
                        br.close();
                        if (line != null && line.contains("|")) {
                            String[] parts = line.split("\\|", -1);
                            if (parts.length >= 2 && !parts[0].trim().isEmpty()) {
                                sSavedToken = sanitizeToken(parts[0]);
                                sSavedChatId = sanitizeChatId(parts[1]);
                                sConfigLoaded = true;
                                break;
                            }
                        }
                    }
                } catch (Throwable ignored) {}
            }
        } finally {
            if (socket != null) {
                try { socket.close(); } catch (Throwable ignored) {}
            }
        }
        return new String[]{sSavedToken, sSavedChatId};
    }

    public static boolean saveConfig(String token, String chatId) {
        if (token != null && !token.trim().isEmpty()) {
            sSavedToken = sanitizeToken(token);
        }
        if (chatId != null && !chatId.trim().isEmpty()) {
            sSavedChatId = sanitizeChatId(chatId);
        }
        sConfigLoaded = true;

        boolean socketSuccess = false;
        Socket socket = null;
        try {
            socket = new Socket();
            socket.connect(new InetSocketAddress("127.0.0.1", 48290), 1000);
            socket.setSoTimeout(1500);
            OutputStream out = socket.getOutputStream();
            String payload = "SET_CONFIG|" + sSavedToken + "|" + sSavedChatId + "\n";
            out.write(payload.getBytes("UTF-8"));
            out.flush();
            BufferedReader reader = new BufferedReader(new InputStreamReader(socket.getInputStream(), "UTF-8"));
            String resp = reader.readLine();
            socketSuccess = "OK".equals(resp);
        } catch (Throwable ignored) {
        } finally {
            if (socket != null) {
                try { socket.close(); } catch (Throwable ignored) {}
            }
        }

        // Direct file fallback
        String[] paths = new String[]{
            "/data/adb/modules/zygisk_floating_menu/telegram.conf",
            "/data/adb/modules/mario_module/telegram.conf",
            "/data/adb/modules/mario_clean_build/telegram.conf",
            "/data/local/tmp/telegram.conf"
        };
        for (String p : paths) {
            try {
                File f = new File(p);
                if (f.getParentFile() != null && f.getParentFile().exists()) {
                    FileWriter fw = new FileWriter(f);
                    fw.write(sSavedToken + "|" + sSavedChatId + "\n");
                    fw.flush();
                    fw.close();
                }
            } catch (Throwable ignored) {}
        }

        // Local REST API sync
        try {
            URL url = new URL("http://127.0.0.1:8080/api/forwarder/config");
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setDoOutput(true);
            conn.setConnectTimeout(400);
            conn.setReadTimeout(500);
            conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            String json = "{\"bot_token\":\"" + escapeJson(sSavedToken) + "\",\"channel_id\":\"" + escapeJson(sSavedChatId) + "\"}";
            OutputStream os = conn.getOutputStream();
            os.write(json.getBytes("UTF-8"));
            os.flush();
            os.close();
            conn.getResponseCode();
            conn.disconnect();
        } catch (Throwable ignored) {}

        return socketSuccess;
    }

    public static String escapeJson(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "\\r");
    }

    public static String escapeHtml(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
