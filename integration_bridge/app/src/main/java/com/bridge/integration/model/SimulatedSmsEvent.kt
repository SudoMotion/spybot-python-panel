package com.bridge.integration.model

data class SimulatedSmsEvent(
    val eventId: String,
    val sender: String,
    val body: String,
    val timestamp: Long = System.currentTimeMillis(),
    val simSlot: Int = 0,
    val scenario: String = "MANUAL_DISPATCH"
)
