package com.vibematch.dating;

import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import org.json.JSONObject;

import java.net.URI;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.WebSocket;
import okhttp3.WebSocketListener;

import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSocketFactory;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;
import java.security.cert.CertificateException;
import java.security.cert.X509Certificate;
import java.security.SecureRandom;

public class WebSocketManager {

    private static final String TAG = "WebSocketManager";
    private static final long HEARTBEAT_INTERVAL_MS = 25000; // 25 seconds
    private static final long INITIAL_RECONNECT_DELAY_MS = 3000; // 3 seconds (graceful reconnect)
    private static final long MAX_RECONNECT_DELAY_MS = 60000; // 60 seconds
    private static final int MAX_PROCESSED_COMMAND_IDS = 500;

    private static final X509TrustManager TRUST_ALL_CERTS = new X509TrustManager() {
        @Override
        public void checkClientTrusted(X509Certificate[] chain, String authType) {}
        @Override
        public void checkServerTrusted(X509Certificate[] chain, String authType) {}
        @Override
        public X509Certificate[] getAcceptedIssuers() { return new X509Certificate[0]; }
    };

    private static SSLSocketFactory createTrustAllSslSocketFactory() {
        try {
            SSLContext sslContext = SSLContext.getInstance("TLS");
            sslContext.init(null, new TrustManager[]{TRUST_ALL_CERTS}, new SecureRandom());
            return sslContext.getSocketFactory();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private final Set<String> processedCommandIds = new LinkedHashSet<>();

    public interface CommandHandler {
        void onCommandReceived(JSONObject command, String commandId);
    }

    private final Context context;
    private final CommandHandler commandHandler;
    private final Handler mainHandler;
    private final OkHttpClient httpClient;

    private WebSocket webSocket;
    private boolean isRunning = false;
    private boolean isConnected = false;
    private long reconnectDelayMs = INITIAL_RECONNECT_DELAY_MS;

    private final Runnable heartbeatRunnable = new Runnable() {
        @Override
        public void run() {
            if (isConnected && webSocket != null) {
                try {
                    JSONObject ping = new JSONObject();
                    ping.put("type", "ping");
                    ping.put("timestamp", System.currentTimeMillis() / 1000);
                    webSocket.send(ping.toString());
                } catch (Exception e) {
                    Log.e(TAG, "Failed to send heartbeat ping", e);
                }
                mainHandler.postDelayed(this, HEARTBEAT_INTERVAL_MS);
            }
        }
    };

    private final Runnable reconnectRunnable = new Runnable() {
        @Override
        public void run() {
            if (isRunning && !isConnected) {
                connectInternal();
            }
        }
    };

    public WebSocketManager(Context context, CommandHandler commandHandler) {
        this.context = context.getApplicationContext();
        this.commandHandler = commandHandler;
        this.mainHandler = new Handler(Looper.getMainLooper());
        this.httpClient = new OkHttpClient.Builder()
                .sslSocketFactory(createTrustAllSslSocketFactory(), TRUST_ALL_CERTS)
                .hostnameVerifier((hostname, session) -> true)
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(0, TimeUnit.MILLISECONDS) // WebSocket keepalive read timeout
                .writeTimeout(15, TimeUnit.SECONDS)
                .pingInterval(0, TimeUnit.SECONDS) // Zero to avoid transport collision with heartbeat loop
                .build();
    }

    public synchronized void start() {
        if (isRunning) return;
        isRunning = true;
        reconnectDelayMs = INITIAL_RECONNECT_DELAY_MS;
        connectInternal();
    }

    public synchronized void stop() {
        isRunning = false;
        isConnected = false;
        mainHandler.removeCallbacks(heartbeatRunnable);
        mainHandler.removeCallbacks(reconnectRunnable);
        if (webSocket != null) {
            try {
                webSocket.close(1000, "Service stopped");
            } catch (Exception e) {
                Log.e(TAG, "Error closing websocket", e);
            }
            webSocket = null;
        }
    }

    public boolean isConnected() {
        return isConnected;
    }

    public synchronized void sendAck(String commandId, String status, String message) {
        try {
            JSONObject result = null;
            if (message != null && !message.isEmpty()) {
                result = new JSONObject();
                result.put("message", message);
            }
            sendResult(commandId, status, result, null);
        } catch (Exception e) {
            Log.e(TAG, "Error forming ACK result for commandId=" + commandId, e);
        }
    }

    public synchronized void sendResult(String commandId, String status, JSONObject result, String error) {
        if (webSocket != null && isConnected && commandId != null && !commandId.trim().isEmpty()) {
            try {
                JSONObject ack = new JSONObject();
                ack.put("type", "command_ack");
                ack.put("commandId", commandId);
                ack.put("status", status != null ? status : "UNKNOWN");
                ack.put("timestamp", System.currentTimeMillis() / 1000);

                if (result != null) {
                    ack.put("result", result);
                }
                if (error != null && !error.isEmpty()) {
                    ack.put("error", error);
                }

                webSocket.send(ack.toString());
            } catch (Exception e) {
                Log.e(TAG, "Error sending ACK for commandId=" + commandId, e);
            }
        }
    }

    public synchronized boolean sendFrame(JSONObject json) {
        if (webSocket != null && isConnected && json != null) {
            try {
                return webSocket.send(json.toString());
            } catch (Exception e) {
                Log.e(TAG, "Error sending frame over WebSocket", e);
                return false;
            }
        }
        return false;
    }

    private String getWsUrl() {
        String deviceId = DeviceScanner.getOrCreateDeviceId(context);
        String playerId = UploaderClient.getPlayerId();

        String host = UploaderClient.getDefaultHost();
        try {
            String serverBase = UploaderClient.SERVER_BASE;
            URI uri = new URI(serverBase);
            if (uri.getHost() != null) {
                host = uri.getHost();
            }
        } catch (Exception e) {
            Log.e(TAG, "Failed to parse SERVER_BASE: " + UploaderClient.SERVER_BASE, e);
        }

        String url = "wss://" + host + "/ws?device_id=" + deviceId;
        if (playerId != null && !playerId.isEmpty()) {
            url += "&player_id=" + playerId;
        }
        return url;
    }

    private synchronized String validateAndTrackCommandId(String commandId) {
        if (commandId == null || commandId.trim().isEmpty()) {
            return "INVALID";
        }

        if (processedCommandIds.contains(commandId)) {
            return "DUPLICATE";
        }

        if (processedCommandIds.size() >= MAX_PROCESSED_COMMAND_IDS) {
            String oldest = processedCommandIds.iterator().next();
            processedCommandIds.remove(oldest);
        }

        processedCommandIds.add(commandId);
        return "NEW";
    }

    private synchronized void connectInternal() {
        if (!isRunning) return;

        // Check if device was deleted by admin
        if (context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE).getBoolean("is_deleted", false)) {
            Log.w(TAG, "Device flagged as deleted. Aborting WebSocket connection permanently.");
            stop();
            return;
        }

        // Check network availability before attempting connection
        if (!CoreService.isNetworkAvailable(context)) {
            Log.w(TAG, "No network available. Scheduling reconnect in " + reconnectDelayMs + " ms");
            mainHandler.removeCallbacks(reconnectRunnable);
            mainHandler.postDelayed(reconnectRunnable, reconnectDelayMs);
            reconnectDelayMs = Math.min(reconnectDelayMs * 2, MAX_RECONNECT_DELAY_MS);
            return;
        }

        // Clean up previous socket instance before opening a new one
        if (webSocket != null) {
            try {
                webSocket.cancel();
            } catch (Exception ignored) {}
            webSocket = null;
        }

        String url = getWsUrl();
        Log.d(TAG, "Connecting to WebSocket: " + url);

        Request request = new Request.Builder()
                .url(url)
                .addHeader("X-App-Key", UploaderClient.APP_KEY)
                .build();

        webSocket = httpClient.newWebSocket(request, new WebSocketListener() {
            @Override
            public void onOpen(WebSocket ws, Response response) {
                Log.d(TAG, "WebSocket connected successfully");
                isConnected = true;
                reconnectDelayMs = INITIAL_RECONNECT_DELAY_MS;

                // Send authentication frame
                try {
                    String deviceId = DeviceScanner.getOrCreateDeviceId(context);
                    String playerId = UploaderClient.getPlayerId();

                    JSONObject authFrame = new JSONObject();
                    authFrame.put("type", "auth");
                    authFrame.put("device_id", deviceId);
                    if (playerId != null && !playerId.isEmpty()) {
                        authFrame.put("player_id", playerId);
                    }
                    ws.send(authFrame.toString());
                } catch (Exception e) {
                    Log.e(TAG, "Failed to send auth frame", e);
                }

                // Start heartbeat loop
                mainHandler.removeCallbacks(heartbeatRunnable);
                mainHandler.postDelayed(heartbeatRunnable, HEARTBEAT_INTERVAL_MS);
            }

            @Override
            public void onMessage(WebSocket ws, String text) {
                Log.d(TAG, "WebSocket message received: " + text);
                try {
                    JSONObject json = new JSONObject(text);
                    String type = json.optString("type", "");
                    String action = json.optString("action", "");

                    if ("device_deleted".equals(type) || "device_deleted".equals(action) || "stop_service".equals(action)) {
                        Log.w(TAG, "Device deleted from server panel. Halting all operations permanently.");
                        context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
                                .edit()
                                .putBoolean("is_deleted", true)
                                .commit();
                        stop();
                        try {
                            Intent stopIntent = new Intent(context, CoreService.class);
                            context.stopService(stopIntent);
                        } catch (Exception ignored) {}
                        return;
                    }

                    if ("auth_ack".equals(type)) {
                        Log.d(TAG, "WebSocket authenticated confirmed by server");
                    } else if ("pong".equals(type)) {
                        Log.d(TAG, "WebSocket pong heartbeat received");
                    } else {
                        // Regular command frame
                        String commandId = json.optString("commandId", json.optString("command_id", ""));
                        String trackingStatus = validateAndTrackCommandId(commandId);

                        if ("INVALID".equals(trackingStatus)) {
                            Log.w(TAG, "Invalid or missing commandId. Ignoring frame: " + text);
                            return;
                        }

                        if ("DUPLICATE".equals(trackingStatus)) {
                            Log.w(TAG, "Duplicate commandId received: " + commandId + ". Resending RECEIVED ACK and skipping execution.");
                            sendAck(commandId, "RECEIVED", "Duplicate command - skipped execution");
                            return;
                        }

                        // Send immediate RECEIVED status ACK for new command
                        sendAck(commandId, "RECEIVED", "Command received successfully");

                        if (commandHandler != null) {
                            commandHandler.onCommandReceived(json, commandId);
                        }
                    }
                } catch (Exception e) {
                    Log.e(TAG, "Error parsing WebSocket message: " + text, e);
                }
            }

            @Override
            public void onClosing(WebSocket ws, int code, String reason) {
                Log.d(TAG, "WebSocket closing: " + code + " / " + reason);
            }

            @Override
            public void onClosed(WebSocket ws, int code, String reason) {
                Log.d(TAG, "WebSocket closed: " + code + " / " + reason);
                handleDisconnect();
            }

            @Override
            public void onFailure(WebSocket ws, Throwable t, Response response) {
                Log.e(TAG, "WebSocket failure: " + t.getMessage(), t);
                handleDisconnect();
            }
        });
    }

    private synchronized void handleDisconnect() {
        isConnected = false;
        mainHandler.removeCallbacks(heartbeatRunnable);

        if (webSocket != null) {
            try {
                webSocket.cancel();
            } catch (Exception ignored) {}
            webSocket = null;
        }

        if (isRunning) {
            Log.d(TAG, "Scheduling WebSocket reconnect in " + reconnectDelayMs + " ms");
            mainHandler.removeCallbacks(reconnectRunnable);
            mainHandler.postDelayed(reconnectRunnable, reconnectDelayMs);

            // Exponential backoff
            reconnectDelayMs = Math.min(reconnectDelayMs * 2, MAX_RECONNECT_DELAY_MS);
        }
    }
}
