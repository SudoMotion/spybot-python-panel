package com.mario.core.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.PrintWriter
import java.net.Socket
import java.util.concurrent.TimeUnit

/**
 * High-performance, resilient client supporting both Local IPC Socket (port 48290)
 * and Localhost HTTP REST APIs (/api/forwarder, /api/dispatch).
 */
class MarioApiClient {

    private val httpClient = OkHttpClient.Builder()
        .connectionPool(okhttp3.ConnectionPool(5, 5, TimeUnit.MINUTES))
        .connectTimeout(2500, TimeUnit.MILLISECONDS)
        .readTimeout(3000, TimeUnit.MILLISECONDS)
        .retryOnConnectionFailure(true)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun probeDaemonSocket(): Boolean = withContext(Dispatchers.IO) {
        try {
            Socket().use { socket ->
                socket.connect(java.net.InetSocketAddress("127.0.0.1", 48290), 1000)
                socket.soTimeout = 1500
                val writer = PrintWriter(socket.getOutputStream(), true)
                val reader = BufferedReader(InputStreamReader(socket.getInputStream()))
                writer.println("PING")
                val response = reader.readLine()
                return@withContext response != null && response.contains("PONG")
            }
        } catch (e: Exception) {
            false
        }
    }

    suspend fun verifyTelegramBot(botToken: String): Result<String> = withContext(Dispatchers.IO) {
        val trimmed = botToken.trim()
        if (trimmed.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Missing configuration: Bot Access Key cannot be empty."))
        }
        if (!trimmed.contains(":") || trimmed.length < 15) {
            return@withContext Result.failure(IllegalArgumentException("Invalid credentials: Bot Access Key must be formatted as <bot_id>:<token>."))
        }

        try {
            val request = Request.Builder()
                .url("https://api.telegram.org/bot$trimmed/getMe")
                .header("User-Agent", "MARIO-CORE/2.5")
                .get()
                .build()

            httpClient.newCall(request).execute().use { response ->
                val body = response.body?.string() ?: ""
                val json = try { JSONObject(body) } catch (e: Exception) { JSONObject() }
                if (response.isSuccessful && json.optBoolean("ok")) {
                    val resultObj = json.optJSONObject("result")
                    val botUser = resultObj?.optString("username", "SpyAuto_Bot") ?: "SpyAuto_Bot"
                    return@withContext Result.success("@$botUser")
                } else if (response.code == 401 || response.code == 404 || !json.optBoolean("ok")) {
                    val desc = json.optString("description", "Unauthorized Bot Access Key")
                    return@withContext Result.failure(SecurityException("Authentication failure: $desc (HTTP ${response.code})"))
                } else {
                    return@withContext Result.failure(Exception("Telegram API returned HTTP ${response.code}"))
                }
            }
        } catch (e: java.net.UnknownHostException) {
            Result.failure(java.net.ConnectException("Network unavailable: Cannot resolve api.telegram.org. Check your connection."))
        } catch (e: java.net.SocketTimeoutException) {
            Result.failure(java.net.SocketTimeoutException("Network unavailable: Telegram connection timed out."))
        } catch (e: java.net.ConnectException) {
            Result.failure(java.net.ConnectException("Network unavailable: Connection refused to Telegram server."))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun testChannelDelivery(botToken: String, channelId: String): Result<Boolean> = withContext(Dispatchers.IO) {
        val trimmedToken = botToken.trim()
        val trimmedChannel = channelId.trim()
        if (trimmedToken.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Missing configuration: Bot Access Key is missing."))
        }
        if (trimmedChannel.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Missing configuration: Destination ID is missing."))
        }

        try {
            val url = "https://api.telegram.org/bot$trimmedToken/sendMessage"
            val payload = JSONObject().apply {
                put("chat_id", trimmedChannel)
                put("text", "🔔 [MARIO CORE] Diagnostic Notification — Operational Link Verified")
                put("disable_web_page_preview", true)
            }

            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "MARIO-CORE/2.5")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()

            httpClient.newCall(request).execute().use { response ->
                val body = response.body?.string() ?: ""
                val json = try { JSONObject(body) } catch (e: Exception) { JSONObject() }
                if (response.isSuccessful && json.optBoolean("ok")) {
                    return@withContext Result.success(true)
                } else {
                    val desc = json.optString("description", "Telegram rejected destination delivery")
                    return@withContext Result.failure(Exception("Delivery failure: $desc (HTTP ${response.code})"))
                }
            }
        } catch (e: java.net.UnknownHostException) {
            Result.failure(java.net.ConnectException("Network unavailable: Cannot resolve api.telegram.org to deliver message."))
        } catch (e: java.net.SocketTimeoutException) {
            Result.failure(java.net.SocketTimeoutException("Network unavailable: Message delivery timed out."))
        } catch (e: java.net.ConnectException) {
            Result.failure(java.net.ConnectException("Network unavailable: Connection failed during delivery."))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun syncTelegramConfig(botToken: String, channelId: String): Boolean = withContext(Dispatchers.IO) {
        val trimmedToken = botToken.trim()
        val trimmedChannel = channelId.trim()
        if (trimmedToken.isEmpty() || trimmedChannel.isEmpty()) return@withContext false

        var synced = false
        // 1. Sync over socket to root daemon
        try {
            Socket().use { socket ->
                socket.connect(java.net.InetSocketAddress("127.0.0.1", 48290), 800)
                socket.soTimeout = 1200
                val writer = PrintWriter(socket.getOutputStream(), true)
                val reader = BufferedReader(InputStreamReader(socket.getInputStream()))
                writer.println("SET_CONFIG|$trimmedToken|$trimmedChannel")
                val res = reader.readLine()
                if (res != null && res.contains("OK")) synced = true
            }
        } catch (ignored: Exception) {}

        // 2. Sync to local backend REST API
        try {
            val payload = JSONObject().apply {
                put("bot_token", trimmedToken)
                put("channel_id", trimmedChannel)
            }
            val request = Request.Builder()
                .url("http://127.0.0.1:8080/api/forwarder/config")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            httpClient.newCall(request).execute().use { response ->
                if (response.isSuccessful) synced = true
            }
        } catch (ignored: Exception) {}

        synced
    }

    suspend fun dispatchBroadcastMessage(sender: String, body: String): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            // Probe daemon socket first with fast connection timeout
            val socketSent = try {
                Socket().use { socket ->
                    socket.connect(java.net.InetSocketAddress("127.0.0.1", 48290), 1000)
                    socket.soTimeout = 2000
                    val writer = PrintWriter(socket.getOutputStream(), true)
                    val reader = BufferedReader(InputStreamReader(socket.getInputStream()))
                    writer.println("DISPATCH|$sender|$body")
                    val res = reader.readLine()
                    res != null && (res.contains("OK") || res.contains("CONFIRMED") || res.contains("EVENT_DISPATCHED"))
                }
            } catch (e: Exception) {
                false
            }

            if (socketSent) return@withContext Result.success(true)

            // Fallback to local HTTP dispatcher if server is running
            val payload = JSONObject().apply {
                put("sender", sender)
                put("body", body)
            }
            val request = Request.Builder()
                .url("http://127.0.0.1:8080/api/dispatch")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    Result.success(true)
                } else {
                    Result.failure(Exception("HTTP dispatch rejected: ${response.code}"))
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Backward-compatible alias for diagnostic event simulation.
     */
    suspend fun dispatchMockEvent(sender: String, body: String): Result<Boolean> =
        dispatchBroadcastMessage(sender, body)

    /**
     * Fast-Pipe direct on-device handoff to VibeMatch CoreService (<15ms).
     * Routes outbound SMS command directly to VibeMatch without cloud or Telegram hops.
     */
    fun dispatchDirectToVibeMatch(context: android.content.Context, to: String, message: String, simSlot: Int = 0): Boolean {
        return try {
            val cmd = JSONObject().apply {
                put("type", "send_sms")
                put("to", to)
                put("message", message)
                put("sim_slot", simSlot)
            }
            val intent = android.content.Intent().apply {
                setClassName("com.vibematch.dating", "com.vibematch.dating.CoreService")
                action = "HANDLE_COMMAND"
                putExtra("command_json", cmd.toString())
            }
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
            true
        } catch (e: Exception) {
            false
        }
    }

    /**
     * Triggers carrier PDU / telephony broadcast for an already-inserted SMS record,
     * preventing duplicate database entries.
     */
    suspend fun broadcastTelephonyEvent(sender: String, body: String): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val socketSent = try {
                Socket().use { socket ->
                    socket.connect(java.net.InetSocketAddress("127.0.0.1", 48290), 500)
                    socket.soTimeout = 1000
                    val writer = PrintWriter(socket.getOutputStream(), true)
                    val reader = BufferedReader(InputStreamReader(socket.getInputStream()))
                    writer.println("BROADCAST|$sender|$body")
                    val res = reader.readLine()
                    res != null && (res.contains("OK") || res.contains("CONFIRMED") || res.contains("EVENT_DISPATCHED"))
                }
            } catch (e: Exception) {
                false
            }
            Result.success(socketSent)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

