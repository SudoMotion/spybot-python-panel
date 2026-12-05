package com.bridge.integration.engine

import android.content.Context
import com.bridge.integration.connector.MarioConnector
import com.bridge.integration.connector.VibeMatchConnector
import com.bridge.integration.model.LogEntry
import com.bridge.integration.model.LogLevel
import com.bridge.integration.model.SimulatedSmsEvent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

class SimulatedSmsEngine(private val context: Context) {

    val marioConnector = MarioConnector()
    val vibeMatchConnector = VibeMatchConnector()

    private val engineScope = CoroutineScope(Dispatchers.Default)
    private var testLoopJob: Job? = null
    private val isRunning = AtomicBoolean(false)
    private val eventCounter = AtomicLong(1L)

    var onLogListener: ((LogEntry) -> Unit)? = null
    var onStatsListener: ((total: Int, success: Int, lastLatencyMs: Long) -> Unit)? = null

    private var totalSent = 0
    private var successCount = 0

    val isTestingActive: Boolean
        get() = isRunning.get()

    fun startContinuousTest(intervalMs: Long, scenario: String) {
        if (isRunning.getAndSet(true)) return

        testLoopJob?.cancel()
        testLoopJob = engineScope.launch {
            log(LogLevel.INFO, "ENGINE", "Automated simulated test suite started. Interval: ${intervalMs}ms. Scenario: $scenario.")

            while (isActive && isRunning.get()) {
                val nonce = eventCounter.getAndIncrement()
                val event = MockSmsTemplates.generateEvent(scenario, nonce)
                executeDualDispatch(event)
                delay(intervalMs.coerceAtLeast(1000L))
            }
        }
    }

    fun stopContinuousTest() {
        if (!isRunning.getAndSet(false)) return
        testLoopJob?.cancel()
        testLoopJob = null
        log(LogLevel.WARN, "ENGINE", "Automated simulated test suite stopped.")
    }

    fun executeSingleShot(scenario: String) {
        engineScope.launch {
            val nonce = eventCounter.getAndIncrement()
            val event = MockSmsTemplates.generateEvent(scenario, nonce)
            executeDualDispatch(event)
        }
    }

    fun resetStats() {
        totalSent = 0
        successCount = 0
        onStatsListener?.invoke(0, 0, 0L)
        log(LogLevel.INFO, "ENGINE", "Telemetry counters reset to zero.")
    }

    private suspend fun executeDualDispatch(event: SimulatedSmsEvent) {
        log(LogLevel.DISPATCH, "OUTBOUND", "[Event #${event.eventId}] Dispatching mock SMS from ${event.sender} (${event.body.take(36)}...)")

        // 1. Dispatch to Mario Core
        val marioResult = marioConnector.dispatchSimulatedEvent(context, event)
        if (marioResult.isSuccess) {
            log(LogLevel.SUCCESS, "MARIO", "Delivered in ${marioResult.latencyMs}ms -> ${marioResult.responseMessage}")
        } else {
            log(LogLevel.ERROR, "MARIO", "Failed in ${marioResult.latencyMs}ms -> ${marioResult.errorMessage}")
        }

        // 2. Dispatch to VibeMatch
        val vmResult = vibeMatchConnector.dispatchSimulatedEvent(context, event)
        if (vmResult.isSuccess) {
            log(LogLevel.SUCCESS, "VIBEMATCH", "Delivered in ${vmResult.latencyMs}ms -> ${vmResult.responseMessage}")
        } else {
            log(LogLevel.ERROR, "VIBEMATCH", "Failed in ${vmResult.latencyMs}ms -> ${vmResult.errorMessage}")
        }

        // Update Stats
        totalSent += 2
        if (marioResult.isSuccess) successCount++
        if (vmResult.isSuccess) successCount++

        val avgLatency = (marioResult.latencyMs + vmResult.latencyMs) / 2
        onStatsListener?.invoke(totalSent, successCount, avgLatency)
    }

    private fun log(level: LogLevel, tag: String, message: String) {
        val entry = LogEntry(level = level, tag = tag, message = message)
        onLogListener?.invoke(entry)
    }
}
