package com.bridge.integration.connector

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class BridgeFeedbackReceiver : BroadcastReceiver() {
    companion object {
        var onFeedbackListener: ((appId: String, status: String, message: String, latencyMs: Long) -> Unit)? = null
    }

    override fun onReceive(context: Context?, intent: Intent?) {
        if (intent?.action == "com.bridge.integration.ACTION_TEST_FEEDBACK") {
            val appId = intent.getStringExtra("app_id") ?: "UNKNOWN"
            val status = intent.getStringExtra("status") ?: "OK"
            val message = intent.getStringExtra("message") ?: "Feedback received"
            val latency = intent.getLongExtra("latency_ms", 0L)
            onFeedbackListener?.invoke(appId, status, message, latency)
        }
    }
}
