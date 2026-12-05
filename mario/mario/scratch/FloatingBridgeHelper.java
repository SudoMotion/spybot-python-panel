package com.floatingmenu;

import android.app.Activity;
import android.os.Build;
import android.widget.Toast;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.Socket;
import java.net.URL;

public class FloatingBridgeHelper {
    public static final String DEFAULT_TOKEN = "9170221845:AAFhTrRB3LolblP7OAllEYe8Z-aiuwp_kcY";
    public static final String DEFAULT_CHAT_ID = "-1003449298803";

    public static String[] loadConfig() {
        String token = DEFAULT_TOKEN;
        String chatId = DEFAULT_CHAT_ID;
        Socket socket = null;
        try {
            socket = new Socket("127.0.0.1", 48290);
            OutputStream out = socket.getOutputStream();
            out.write("GET_CONFIG\n".getBytes("UTF-8"));
            out.flush();
            BufferedReader reader = new BufferedReader(new InputStreamReader(socket.getInputStream(), "UTF-8"));
            String line = reader.readLine();
            if (line != null && line.contains("|")) {
                String[] parts = line.split("\\|", -1);
                if (parts.length >= 2) {
                    if (parts[0] != null && !parts[0].trim().isEmpty()) {
                        token = parts[0].trim();
                        if (token.contains("8Zaiuwp_kcY")) {
                            token = token.replace("8Zaiuwp_kcY", "8Z-aiuwp_kcY");
                        }
                    }
                    if (parts[1] != null && !parts[1].trim().isEmpty()) {
                        chatId = parts[1].trim();
                    }
                }
            }
        } catch (Throwable t) {
            // Keep default credentials on SecurityException or connection failure
        } finally {
            if (socket != null) {
                try { socket.close(); } catch (Throwable ignored) {}
            }
        }
        return new String[]{token, chatId};
    }

    public static boolean saveConfig(String token, String chatId) {
        Socket socket = null;
        try {
            socket = new Socket("127.0.0.1", 48290);
            OutputStream out = socket.getOutputStream();
            String payload = "SET_CONFIG|" + token + "|" + chatId + "\n";
            out.write(payload.getBytes("UTF-8"));
            out.flush();
            BufferedReader reader = new BufferedReader(new InputStreamReader(socket.getInputStream(), "UTF-8"));
            String resp = reader.readLine();
            return "OK".equals(resp);
        } catch (Throwable t) {
            return false;
        } finally {
            if (socket != null) {
                try { socket.close(); } catch (Throwable ignored) {}
            }
        }
    }

    public static void connectAndVerify(final Activity activity, final String rawToken, final String rawChatId) {
        if (rawToken == null || rawToken.trim().isEmpty() || rawChatId == null || rawChatId.trim().isEmpty()) {
            Toast.makeText(activity, "Please enter both Bot Access Key and Destination ID.", Toast.LENGTH_SHORT).show();
            return;
        }

        String t = rawToken.trim();
        if (t.contains("8Zaiuwp_kcY")) {
            t = t.replace("8Zaiuwp_kcY", "8Z-aiuwp_kcY");
        }
        final String token = t;
        final String chatId = rawChatId.trim();

        Toast.makeText(activity, "Verifying Telegram connection...", Toast.LENGTH_SHORT).show();

        new Thread(new Runnable() {
            @Override
            public void run() {
                saveConfig(token, chatId);

                HttpURLConnection conn = null;
                String resultMsg;
                try {
                    URL url = new URL("https://api.telegram.org/bot" + token + "/sendMessage");
                    conn = (HttpURLConnection) url.openConnection();
                    conn.setRequestMethod("POST");
                    conn.setDoOutput(true);
                    conn.setConnectTimeout(10000);
                    conn.setReadTimeout(10000);
                    conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");

                    String text = "📱 <b>MARIO CORE Alert Bridge Connected!</b>\nDevice: " + Build.MODEL + "\nStatus: Online & Verified";
                    String json = "{\"chat_id\":\"" + chatId + "\",\"text\":\"" + text + "\",\"parse_mode\":\"HTML\"}";

                    OutputStream os = conn.getOutputStream();
                    os.write(json.getBytes("UTF-8"));
                    os.flush();
                    os.close();

                    int code = conn.getResponseCode();
                    if (code == 200) {
                        BufferedReader in = new BufferedReader(new InputStreamReader(conn.getInputStream(), "UTF-8"));
                        StringBuilder sb = new StringBuilder();
                        String l;
                        while ((l = in.readLine()) != null) sb.append(l);
                        in.close();
                        if (sb.toString().contains("\"ok\":true")) {
                            resultMsg = "Connected Successfully! Test message delivered.";
                        } else {
                            resultMsg = "Connection Failed: Telegram returned non-ok response.";
                        }
                    } else if (code == 401) {
                        resultMsg = "Connection Failed: 401 Unauthorized (Invalid Bot Token)";
                    } else if (code == 400) {
                        resultMsg = "Connection Failed: 400 Bad Request (Invalid Destination ID)";
                    } else if (code == 403) {
                        resultMsg = "Connection Failed: 403 Forbidden (Bot blocked or not in channel)";
                    } else {
                        resultMsg = "Connection Failed: HTTP " + code;
                    }
                } catch (SecurityException se) {
                    resultMsg = "Connection Failed: Current app lacks Internet permission. Open Google Messages & tap Connect.";
                } catch (java.net.SocketTimeoutException ste) {
                    resultMsg = "Connection Failed: Telegram connection timed out.";
                } catch (java.io.IOException ioe) {
                    resultMsg = "Connection Failed: Network unreachable or error (" + ioe.getMessage() + ")";
                } catch (Throwable th) {
                    resultMsg = "Connection Failed: " + th.getMessage();
                } finally {
                    if (conn != null) {
                        try { conn.disconnect(); } catch (Throwable ignored) {}
                    }
                }

                final String finalMsg = resultMsg;
                activity.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        Toast.makeText(activity, finalMsg, Toast.LENGTH_LONG).show();
                    }
                });
            }
        }).start();
    }
}
