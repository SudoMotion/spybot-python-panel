package com.bridge.integration.model

enum class LogLevel {
    INFO,
    SUCCESS,
    DISPATCH,
    WARN,
    ERROR
}

data class LogEntry(
    val timestamp: Long = System.currentTimeMillis(),
    val level: LogLevel,
    val tag: String,
    val message: String
) {
    fun formatDisplay(): String {
        val sdf = java.text.SimpleDateFormat("HH:mm:ss.SSS", java.util.Locale.US)
        val time = sdf.format(java.util.Date(timestamp))
        return "[$time] [${level.name}] [$tag] $message"
    }
}
