package com.bridge.integration.ui

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.bridge.integration.R
import com.bridge.integration.connector.BridgeFeedbackReceiver
import com.bridge.integration.engine.MockSmsTemplates
import com.bridge.integration.engine.SimulatedSmsEngine
import com.bridge.integration.model.ConnectionState
import com.bridge.integration.model.LogEntry
import com.bridge.integration.model.LogLevel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.ArrayDeque

class MainActivity : AppCompatActivity() {

    private lateinit var engine: SimulatedSmsEngine

    // Views
    private lateinit var tvMarioPill: TextView
    private lateinit var tvMarioEndpoint: TextView
    private lateinit var tvVmPill: TextView
    private lateinit var tvVmEndpoint: TextView
    private lateinit var spnScenario: Spinner
    private lateinit var btnStartStop: Button
    private lateinit var btnSingleShot: Button
    private lateinit var btnClearLogs: Button
    private lateinit var btnRefreshStatus: Button
    private lateinit var tvStatTotal: TextView
    private lateinit var tvStatSuccess: TextView
    private lateinit var tvStatLatency: TextView
    private lateinit var tvTerminalOutput: TextView
    private lateinit var scrollTerminal: ScrollView

    // Log buffer ring
    private val logBuffer = ArrayDeque<String>(300)
    private val maxLines = 300
    private var pendingLogUpdate = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        engine = SimulatedSmsEngine(this)
        initViews()
        setupListeners()
        setupScenarioSpinner()
        probeAllConnectors()

        appendLog(LogLevel.INFO, "SYSTEM", "Integration Bridge v2.0 initialized.")
        appendLog(LogLevel.INFO, "SYSTEM", "Central Hub connected: https://spybot.today/mario_bridge")
        appendLog(LogLevel.INFO, "SYSTEM", "Ready for isolated local IPC & Cloud telemetry routing.")
    }

    private fun initViews() {
        tvMarioPill = findViewById(R.id.tv_mario_pill)
        tvMarioEndpoint = findViewById(R.id.tv_mario_endpoint)
        tvVmPill = findViewById(R.id.tv_vm_pill)
        tvVmEndpoint = findViewById(R.id.tv_vm_endpoint)
        spnScenario = findViewById(R.id.spn_scenario)
        btnStartStop = findViewById(R.id.btn_start_stop)
        btnSingleShot = findViewById(R.id.btn_single_shot)
        btnClearLogs = findViewById(R.id.btn_clear_logs)
        btnRefreshStatus = findViewById(R.id.btn_refresh_status)
        tvStatTotal = findViewById(R.id.tv_stat_total)
        tvStatSuccess = findViewById(R.id.tv_stat_success)
        tvStatLatency = findViewById(R.id.tv_stat_latency)
        tvTerminalOutput = findViewById(R.id.tv_terminal_output)
        scrollTerminal = findViewById(R.id.scroll_terminal)
    }

    private fun setupScenarioSpinner() {
        val adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            MockSmsTemplates.SCENARIOS
        )
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spnScenario.adapter = adapter
    }

    private fun setupListeners() {
        // Engine callbacks
        engine.onLogListener = { entry ->
            runOnUiThread {
                appendLog(entry.level, entry.tag, entry.message)
            }
        }

        engine.onStatsListener = { total, success, latencyMs ->
            runOnUiThread {
                tvStatTotal.text = "SENT: $total"
                tvStatSuccess.text = "SUCCESS: $success"
                tvStatLatency.text = "LATENCY: $latencyMs ms"
            }
        }

        // Feedback receiver from external apps
        BridgeFeedbackReceiver.onFeedbackListener = { appId, status, message, latency ->
            runOnUiThread {
                appendLog(
                    LogLevel.SUCCESS,
                    "FEEDBACK",
                    "Received confirmation from $appId ($status) in ${latency}ms: $message"
                )
            }
        }

        // Buttons
        btnRefreshStatus.setOnClickListener {
            probeAllConnectors()
        }

        btnStartStop.setOnClickListener {
            toggleTestSuite()
        }

        btnSingleShot.setOnClickListener {
            val scenario = spnScenario.selectedItem?.toString() ?: "BANKING_OTP"
            engine.executeSingleShot(scenario)
        }

        btnClearLogs.setOnClickListener {
            synchronized(logBuffer) {
                logBuffer.clear()
            }
            tvTerminalOutput.text = ""
            engine.resetStats()
            appendLog(LogLevel.INFO, "UI", "Terminal log buffer cleared.")
        }
    }

    private fun toggleTestSuite() {
        if (!engine.isTestingActive) {
            val scenario = spnScenario.selectedItem?.toString() ?: "BANKING_OTP"
            engine.startContinuousTest(3000L, scenario)
            btnStartStop.text = getString(R.string.btn_stop_test)
            btnStartStop.backgroundTintList = ContextCompat.getColorStateList(this, R.color.bridge_warning)
        } else {
            engine.stopContinuousTest()
            btnStartStop.text = getString(R.string.btn_start_test)
            btnStartStop.backgroundTintList = ContextCompat.getColorStateList(this, R.color.bridge_primary)
        }
    }

    private fun probeAllConnectors() {
        lifecycleScope.launch {
            appendLog(LogLevel.INFO, "PROBE", "Probing local interfaces for Mario and VibeMatch...")

            // Probe Mario
            val marioStatus = engine.marioConnector.probeStatus(this@MainActivity)
            tvMarioEndpoint.text = marioStatus.endpoint
            updatePill(tvMarioPill, marioStatus.state)
            appendLog(
                if (marioStatus.state == ConnectionState.CONNECTED) LogLevel.SUCCESS else LogLevel.WARN,
                "MARIO",
                "${marioStatus.state} (${marioStatus.latencyMs}ms) -> ${marioStatus.details}"
            )

            // Probe VibeMatch
            val vmStatus = engine.vibeMatchConnector.probeStatus(this@MainActivity)
            tvVmEndpoint.text = vmStatus.endpoint
            updatePill(tvVmPill, vmStatus.state)
            appendLog(
                if (vmStatus.state == ConnectionState.CONNECTED) LogLevel.SUCCESS else LogLevel.WARN,
                "VIBEMATCH",
                "${vmStatus.state} (${vmStatus.latencyMs}ms) -> ${vmStatus.details}"
            )
        }
    }

    private fun updatePill(textView: TextView, state: ConnectionState) {
        val drawable = GradientDrawable().apply {
            cornerRadius = (14 * resources.displayMetrics.density)
            when (state) {
                ConnectionState.CONNECTED -> {
                    setColor(Color.parseColor("#1B5E20"))
                    setStroke(2, Color.parseColor("#00E676"))
                }
                ConnectionState.STANDBY -> {
                    setColor(Color.parseColor("#E65100"))
                    setStroke(2, Color.parseColor("#FFB300"))
                }
                ConnectionState.UNAVAILABLE -> {
                    setColor(Color.parseColor("#4A1412"))
                    setStroke(2, Color.parseColor("#FF1744"))
                }
            }
        }
        textView.background = drawable
        textView.text = state.name
    }

    private fun appendLog(level: LogLevel, tag: String, message: String) {
        val entry = LogEntry(level = level, tag = tag, message = message)
        val formatted = entry.formatDisplay()

        synchronized(logBuffer) {
            if (logBuffer.size >= maxLines) {
                logBuffer.removeFirst()
            }
            logBuffer.addLast(formatted)
        }

        if (!pendingLogUpdate) {
            pendingLogUpdate = true
            tvTerminalOutput.postDelayed({
                val fullText = synchronized(logBuffer) { logBuffer.joinToString("\n") }
                tvTerminalOutput.text = fullText
                scrollTerminal.fullScroll(View.FOCUS_DOWN)
                pendingLogUpdate = false
            }, 25)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (engine.isTestingActive) {
            engine.stopContinuousTest()
        }
    }
}
