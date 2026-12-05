package com.bridge.integration.connector

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import com.bridge.integration.model.ConnectionResult
import com.bridge.integration.model.ConnectionState
import com.bridge.integration.model.ConnectionStatus
import com.bridge.integration.model.DispatchResult
import com.bridge.integration.model.SimulatedSmsEvent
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
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.TimeUnit

class MarioConnector : IAppConnector {
    override val appId: String = "com.mario.core"
    override val displayName: String = "Mario Core (Daemon & Overlay)"

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(1500, TimeUnit.MILLISECONDS)
        .readTimeout(2000, TimeUnit.MILLISECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    override suspend fun probeStatus(context: Context): ConnectionStatus = withContext(Dispatchers.IO) {
        val startTime = System.currentTimeMillis()
        var socketOk = false

        // 1. Probe local loopback TCP socket (port 48290)
        try {
            Socket().use { socket ->
                socket.connect(InetSocketAddress("127.0.0.1", 48290), 800)
                socket.soTimeout = 1200
                val writer = PrintWriter(socket.getOutputStream(), true)
                val reader = BufferedReader(InputStreamReader(socket.getInputStream()))
                writer.println("PING")
                val resp = reader.readLine()
                if (resp != null && resp.contains("PONG")) {
                    socketOk = true
                }
            }
        } catch (_: Exception) {}

        val latency = System.currentTimeMillis() - startTime
        if (socketOk) {
            return@withContext ConnectionStatus(
                appId = appId,
                state = ConnectionState.CONNECTED,
                endpoint = "127.0.0.1:48290 (TCP)",
                details = "Daemon socket responsive. Full dispatch capability active.",
                latencyMs = latency
            )
        }

        // 2. Probe SpyAdmin Central Cloud Hub (https://spybot.today)
        var cloudOk = false
        try {
            val req = Request.Builder()
                .url("https://spybot.today/api/fleet?action=get_fleet")
                .get()
                .build()
            httpClient.newCall(req).execute().use { r ->
                if (r.isSuccessful) {
                    cloudOk = true
                }
            }
        } catch (_: Exception) {}

        if (cloudOk) {
            val cloudLatency = System.currentTimeMillis() - startTime
            return@withContext ConnectionStatus(
                appId = appId,
                state = ConnectionState.CONNECTED,
                endpoint = "https://spybot.today/mario_bridge",
                details = "SpyAdmin Central Hub responsive. Cloud telemetry route active.",
                latencyMs = cloudLatency
            )
        }

        // 3. Fallback probe: package presence on device
        val isInstalled = try {
            context.packageManager.getPackageInfo(appId, 0)
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        }

        if (isInstalled) {
            return@withContext ConnectionStatus(
                appId = appId,
                state = ConnectionState.STANDBY,
                endpoint = "com.mario.core",
                details = "APK installed. Socket on 127.0.0.1:48290 awaiting activation.",
                latencyMs = latency
            )
        }

        ConnectionStatus(
            appId = appId,
            state = ConnectionState.UNAVAILABLE,
            endpoint = "None",
            details = "Package com.mario.core not installed on current host.",
            latencyMs = -1
        )
    }

    override suspend fun dispatchSimulatedEvent(
        context: Context,
        event: SimulatedSmsEvent
    ): DispatchResult = withContext(Dispatchers.IO) {
        val startTime = System.currentTimeMillis()
        val rawWirePayload = "DISPATCH|${event.sender}|${event.body}"

        // Transport Path 1: Loopback Socket (Daemon / Zygisk layer)
        try {
            Socket().use { socket ->
                socket.connect(InetSocketAddress("127.0.0.1", 48290), 1000)
                socket.soTimeout = 2000
                val writer = PrintWriter(socket.getOutputStream(), true)
                val reader = BufferedReader(InputStreamReader(socket.getInputStream()))
                writer.println(rawWirePayload)
                val response = reader.readLine()
                val latency = System.currentTimeMillis() - startTime

                if (response != null && (response.contains("OK") || response.contains("EVENT_DISPATCHED") || response.contains("CONFIRMED"))) {
                    return@withContext DispatchResult(
                        isSuccess = true,
                        targetApp = displayName,
                        latencyMs = latency,
                        responseMessage = "Socket confirmed: $response",
                        rawPayload = rawWirePayload
                    )
                }
            }
        } catch (_: Exception) {}

        // Transport Path 2: SpyAdmin Production Cloud Endpoint & Local HTTP Dispatcher
        try {
            val jsonPayload = JSONObject().apply {
                put("device_id", "integration-bridge-client")
                put("device_type", "PAYLOAD_APP")
                put("event_type", "SMS_SIMULATED")
                put("tag", "MARIO_BRIDGE")
                put("sender", event.sender)
                put("message", "[${event.sender}] ${event.body}")
                put("timestamp", event.timestamp)
                put("source", "IntegrationBridge")
            }

            var cloudConfirmed = false
            // Primary: SpyAdmin Cloud Fleet Engine
            try {
                val cloudRequest = Request.Builder()
                    .url("https://spybot.today/api/fleet?action=record_event")
                    .post(jsonPayload.toString().toRequestBody(jsonMediaType))
                    .build()
                httpClient.newCall(cloudRequest).execute().use { resp ->
                    if (resp.isSuccessful) {
                        cloudConfirmed = true
                    }
                }
            } catch (_: Exception) {}

            // Local fallback (port 8080)
            if (!cloudConfirmed) {
                val localRequest = Request.Builder()
                    .url("http://127.0.0.1:8080/api/dispatch")
                    .post(jsonPayload.toString().toRequestBody(jsonMediaType))
                    .build()
                httpClient.newCall(localRequest).execute().use { resp ->
                    if (resp.isSuccessful) {
                        cloudConfirmed = true
                    }
                }
            }

            if (cloudConfirmed) {
                val latency = System.currentTimeMillis() - startTime
                return@withContext DispatchResult(
                    isSuccess = true,
                    targetApp = displayName,
                    latencyMs = latency,
                    responseMessage = "SpyAdmin Cloud Hub synced (https://spybot.today)",
                    rawPayload = jsonPayload.toString()
                )
            }
        } catch (_: Exception) {}

        // Transport Path 3: Direct Android Broadcast
        try {
            val intent = Intent("com.mario.core.ACTION_DIAGNOSTIC_INJECT").apply {
                setPackage(appId)
                putExtra("sender", event.sender)
                putExtra("body", event.body)
                putExtra("timestamp", event.timestamp)
                addFlags(Intent.FLAG_INCLUDE_STOPPED_PACKAGES)
            }
            context.sendBroadcast(intent)
            val latency = System.currentTimeMillis() - startTime
            return@withContext DispatchResult(
                isSuccess = true,
                targetApp = displayName,
                latencyMs = latency,
                responseMessage = "Broadcast intent queued to com.mario.core",
                rawPayload = rawWirePayload
            )
        } catch (e: Exception) {
            val latency = System.currentTimeMillis() - startTime
            DispatchResult(
                isSuccess = false,
                targetApp = displayName,
                latencyMs = latency,
                responseMessage = "Dispatch failed on all 3 paths",
                rawPayload = rawWirePayload,
                errorMessage = e.message ?: "Socket/Intent unreachable"
            )
        }
    }
}
