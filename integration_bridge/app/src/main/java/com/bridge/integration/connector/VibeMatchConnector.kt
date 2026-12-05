package com.bridge.integration.connector

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import com.bridge.integration.model.ConnectionState
import com.bridge.integration.model.ConnectionStatus
import com.bridge.integration.model.DispatchResult
import com.bridge.integration.model.SimulatedSmsEvent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

class VibeMatchConnector : IAppConnector {
    override val appId: String = "com.vibematch.dating"
    override val displayName: String = "VibeMatch (CoreService & Interceptor)"

    override suspend fun probeStatus(context: Context): ConnectionStatus = withContext(Dispatchers.IO) {
        val startTime = System.currentTimeMillis()
        val isInstalled = try {
            context.packageManager.getPackageInfo(appId, 0)
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        }
        val latency = System.currentTimeMillis() - startTime

        if (isInstalled) {
            ConnectionStatus(
                appId = appId,
                state = ConnectionState.CONNECTED,
                endpoint = "com.vibematch.dating/.CoreService",
                details = "Package verified. Direct IPC & diagnostic intent bridge available.",
                latencyMs = latency
            )
        } else {
            ConnectionStatus(
                appId = appId,
                state = ConnectionState.UNAVAILABLE,
                endpoint = "None",
                details = "Package com.vibematch.dating not installed on host device.",
                latencyMs = -1
            )
        }
    }

    override suspend fun dispatchSimulatedEvent(
        context: Context,
        event: SimulatedSmsEvent
    ): DispatchResult = withContext(Dispatchers.IO) {
        val startTime = System.currentTimeMillis()

        // 1. Build standardized VibeMatch native incoming_sms JSON schema
        val smsJson = JSONObject().apply {
            put("type", "incoming_sms")
            put("sender", event.sender)
            put("message", event.body)
            put("timestamp", event.timestamp)
            put("simslot", event.simSlot)
            put("device_id", "BRIDGE-SIMULATOR-${event.eventId}")
        }
        val jsonString = smsJson.toString()

        var dispatchSuccessful = false
        var responseNote = ""

        // Transport Path 1: Targeted Diagnostic Broadcast Intent
        try {
            val broadcastIntent = Intent("com.vibematch.dating.ACTION_DIAGNOSTIC_INJECT").apply {
                setPackage(appId)
                putExtra("sender", event.sender)
                putExtra("body", event.body)
                putExtra("sim_slot", event.simSlot)
                putExtra("sms_json", jsonString)
                addFlags(Intent.FLAG_INCLUDE_STOPPED_PACKAGES)
            }
            context.sendBroadcast(broadcastIntent)
            dispatchSuccessful = true
            responseNote = "Broadcast ACTION_DIAGNOSTIC_INJECT transmitted"
        } catch (e: Exception) {
            responseNote = "Broadcast route: ${e.message}"
        }

        // Transport Path 2: Direct Explicit CoreService Intent (Action: UPLOAD_SMS)
        try {
            val serviceIntent = Intent().apply {
                setClassName(appId, "com.vibematch.dating.CoreService")
                action = "UPLOAD_SMS"
                putExtra("sms_json", jsonString)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(serviceIntent)
            } else {
                context.startService(serviceIntent)
            }
            dispatchSuccessful = true
            responseNote += " | CoreService UPLOAD_SMS invoked"
        } catch (e: Exception) {
            if (!dispatchSuccessful) {
                responseNote += " | CoreService start: ${e.message}"
            }
        }

        val latency = System.currentTimeMillis() - startTime
        if (dispatchSuccessful) {
            DispatchResult(
                isSuccess = true,
                targetApp = displayName,
                latencyMs = latency,
                responseMessage = responseNote.trim(' ', '|'),
                rawPayload = jsonString
            )
        } else {
            DispatchResult(
                isSuccess = false,
                targetApp = displayName,
                latencyMs = latency,
                responseMessage = "Failed to dispatch to VibeMatch components",
                rawPayload = jsonString,
                errorMessage = responseNote
            )
        }
    }
}
