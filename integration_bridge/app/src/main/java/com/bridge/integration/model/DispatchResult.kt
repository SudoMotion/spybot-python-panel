package com.bridge.integration.model

data class DispatchResult(
    val isSuccess: Boolean,
    val targetApp: String,
    val latencyMs: Long,
    val responseMessage: String,
    val rawPayload: String,
    val errorMessage: String? = null
)
