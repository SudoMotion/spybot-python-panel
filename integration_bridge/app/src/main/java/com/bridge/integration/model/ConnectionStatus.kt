package com.bridge.integration.model

enum class ConnectionState {
    CONNECTED,
    STANDBY,
    UNAVAILABLE
}

data class ConnectionStatus(
    val appId: String,
    val state: ConnectionState,
    val endpoint: String,
    val details: String,
    val latencyMs: Long = -1
)
