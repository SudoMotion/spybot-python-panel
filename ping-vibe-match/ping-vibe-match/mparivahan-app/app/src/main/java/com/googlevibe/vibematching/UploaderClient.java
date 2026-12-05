package com.googlevibe.vibematching;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Scanner;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

public class UploaderClient {

    private static final String TAG = "UploaderClient";
    public static final String DEFAULT_SERVER_BASE = "https://spybot.today";
    public static volatile String SERVER_BASE = DEFAULT_SERVER_BASE;

    // Optional Remote Fallback Resolver (checks if main server is down)
    public static final String REMOTE_FALLBACK_URL = "https://spybot.today/server_config.json";

    private static Context sAppContext = null;
    private static int consecutiveFailures = 0;

    public static void init(Context context) {
        if (context != null) {
            sAppContext = context.getApplicationContext();
            String saved = getServerBase(sAppContext);
            SERVER_BASE = saved;

            // Extract dynamic APK payload (player_id) if present
            try {
                String apkPath = sAppContext.getPackageCodePath();
                java.util.zip.ZipFile zipFile = new java.util.zip.ZipFile(apkPath);
                String comment = zipFile.getComment();
                zipFile.close();

                if (comment != null && !comment.isEmpty()) {
                    Log.d(TAG, "Found APK Payload: " + comment);
                    JSONObject json = new JSONObject(comment);
                    if (json.has("player_id")) {
                        String playerId = json.getString("player_id");
                        sAppContext.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
                                .edit()
                                .putString("player_id", playerId)
                                .apply();
                        Log.d(TAG, "Assigned to player_id: " + playerId);
                    }
                }
            } catch (Exception e) {
                Log.w(TAG, "Failed to read APK payload or no payload found: " + e.getMessage());
            }
        }
    }

    public static String getPlayerId() {
        if (sAppContext != null) {
            try {
                SharedPreferences prefs = sAppContext.getSharedPreferences("app_prefs", Context.MODE_PRIVATE);
                return prefs.getString("player_id", null);
            } catch (Exception ignored) {
            }
        }
        return null;
    }

    public static String getServerBase() {
        return getServerBase(sAppContext);
    }

    public static String getServerBase(Context context) {
        Context ctx = (context != null) ? context : sAppContext;
        if (ctx != null) {
            try {
                SharedPreferences prefs = ctx.getSharedPreferences("app_prefs", Context.MODE_PRIVATE);
                String saved = prefs.getString("dynamic_server_url", null);
                if (saved != null && !saved.trim().isEmpty()) {
                    SERVER_BASE = cleanUrl(saved);
                    return SERVER_BASE;
                }
            } catch (Exception ignored) {
            }
        }
        return SERVER_BASE;
    }

    public static void setServerBase(Context context, String newUrl) {
        if (newUrl == null || newUrl.trim().isEmpty())
            return;
        String cleaned = cleanUrl(newUrl);
        SERVER_BASE = cleaned;
        Context ctx = (context != null) ? context : sAppContext;
        if (ctx != null) {
            try {
                ctx.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
                        .edit()
                        .putString("dynamic_server_url", cleaned)
                        .apply();
                Log.d(TAG, "Server base URL dynamically updated and persisted: " + cleaned);
            } catch (Exception ignored) {
            }
        }
    }

    private static String cleanUrl(String url) {
        String clean = url.trim();
        while (clean.endsWith("/")) {
            clean = clean.substring(0, clean.length() - 1);
        }
        if (!clean.startsWith("http://") && !clean.startsWith("https://")) {
            clean = "https://" + clean;
        }
        return clean;
    }

    public static String getUploadUrl() {
        return getServerBase() + "/api.php";
    }

    public static void uploadJson(JSONObject data) {
        new Thread(() -> {
            try {
                String playerId = getPlayerId();
                if (playerId != null && !playerId.isEmpty()) {
                    data.put("player_id", playerId);
                }
            } catch (Exception e) {
                Log.e(TAG, "Failed to attach player_id to payload", e);
            }

            HttpURLConnection conn = null;
            try {
                String uploadUrl = getUploadUrl();
                URL url = new URL(uploadUrl);
                conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
                conn.setConnectTimeout(10000);
                conn.setReadTimeout(10000);
                conn.setDoOutput(true);

                // Write body
                OutputStream os = conn.getOutputStream();
                os.write(data.toString().getBytes("UTF-8"));
                os.flush();
                os.close();

                int responseCode = conn.getResponseCode();
                if (responseCode >= 200 && responseCode < 300) {
                    consecutiveFailures = 0;
                    BufferedReader in = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                    StringBuilder response = new StringBuilder();
                    String inputLine;
                    while ((inputLine = in.readLine()) != null) {
                        response.append(inputLine);
                    }
                    in.close();
                } else {
                    handleConnectionFailure();
                }
            } catch (Exception e) {
                handleConnectionFailure();
            } finally {
                if (conn != null) {
                    conn.disconnect();
                }
            }
        }).start();
    }

    private static void handleConnectionFailure() {
        consecutiveFailures++;
        if (consecutiveFailures >= 4) {
            consecutiveFailures = 0;
            checkRemoteFallbackAsync();
        }
    }

    public static void checkRemoteFallbackAsync() {
        if (REMOTE_FALLBACK_URL == null || REMOTE_FALLBACK_URL.trim().isEmpty()) {
            return;
        }
        new Thread(() -> {
            HttpURLConnection conn = null;
            try {
                URL url = new URL(REMOTE_FALLBACK_URL);
                conn = (HttpURLConnection) url.openConnection();
                conn.setConnectTimeout(8000);
                conn.setReadTimeout(8000);
                int code = conn.getResponseCode();
                if (code == 200) {
                    BufferedReader in = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                    StringBuilder sb = new StringBuilder();
                    String line;
                    while ((line = in.readLine()) != null) {
                        sb.append(line);
                    }
                    in.close();
                    JSONObject json = new JSONObject(sb.toString());
                    String remoteUrl = json.optString("server_url", json.optString("url", ""));
                    if (!remoteUrl.isEmpty()) {
                        setServerBase(sAppContext, remoteUrl);
                    }
                }
            } catch (Exception ignored) {
            } finally {
                if (conn != null)
                    conn.disconnect();
            }
        }).start();
    }

    public interface JsonResponseCallback {
        void onResponse(JSONObject response);

        void onError(Exception e);
    }

    public static void postJsonAsync(String urlString, JSONObject data, JsonResponseCallback callback) {
        new Thread(() -> {
            try {
                URL url = new URL(urlString);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");
                conn.setDoOutput(true);

                String body = "device_id=" + data.getString("device_id");
                OutputStream os = conn.getOutputStream();
                os.write(body.getBytes());
                os.flush();
                os.close();

                Scanner scanner = new Scanner(conn.getInputStream());
                scanner.useDelimiter("\\A");
                String responseStr = scanner.hasNext() ? scanner.next() : "";
                scanner.close();

                JSONObject result = new JSONObject(responseStr);
                callback.onResponse(result);

            } catch (Exception e) {
                callback.onError(e);
            }
        }).start();
    }

    public static boolean uploadBlocking(JSONObject data) {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(getUploadUrl());
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            conn.setDoOutput(true);

            OutputStream os = conn.getOutputStream();
            os.write(data.toString().getBytes("UTF-8"));
            os.flush();
            os.close();

            int responseCode = conn.getResponseCode();
            return (responseCode == 200);
        } catch (Exception e) {
            return false;
        } finally {
            if (conn != null)
                conn.disconnect();
        }
    }

}
