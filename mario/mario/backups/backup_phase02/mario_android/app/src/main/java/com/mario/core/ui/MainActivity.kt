package com.mario.core.ui

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.EditText
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.material.switchmaterial.SwitchMaterial
import com.mario.core.R
import com.mario.core.data.MarioApiClient
import com.mario.core.data.SecureStorage
import com.mario.core.service.MarioFloatingService
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Native Android Main Application Activity for MARIO CORE.
 * Provides genuine Android controls, lifecycle awareness, and clean UI architecture.
 */
class MainActivity : AppCompatActivity() {

    private lateinit var secureStorage: SecureStorage
    private val apiClient = MarioApiClient()

    private lateinit var tvTerminalOutput: TextView
    private lateinit var terminalScroll: ScrollView
    private lateinit var btnToggleFloating: Button

    private var isFloatingServiceRunning = false

    private val stateSyncReceiver = object : android.content.BroadcastReceiver() {
        override fun onReceive(context: android.content.Context?, intent: android.content.Intent?) {
            if (intent?.action == MarioFloatingService.ACTION_STATE_CHANGED) {
                loadPersistedState()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        secureStorage = SecureStorage.getInstance(this)

        initViews()
        loadPersistedState()
        appendTerminalLog("INFO", "MAIN_UI", "Native Android Activity started successfully.")

        val filter = android.content.IntentFilter(MarioFloatingService.ACTION_STATE_CHANGED)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(stateSyncReceiver, filter, android.content.Context.RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(stateSyncReceiver, filter)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        try {
            unregisterReceiver(stateSyncReceiver)
        } catch (e: Exception) {}
    }

    private fun initViews() {
        tvTerminalOutput = findViewById(R.id.tv_terminal_output)
        terminalScroll = findViewById(R.id.terminal_scroll)
        btnToggleFloating = findViewById(R.id.btn_toggle_floating_service)

        val swDiagMode = findViewById<SwitchMaterial>(R.id.sw_diag_mode)
        val swSysMonitor = findViewById<SwitchMaterial>(R.id.sw_sys_monitor)
        val swIncoming = findViewById<SwitchMaterial>(R.id.sw_incoming_sms)
        val swOutgoing = findViewById<SwitchMaterial>(R.id.sw_outgoing_sms)

        val etSender = findViewById<EditText>(R.id.et_sender_id)
        val etBody = findViewById<EditText>(R.id.et_message_body)
        val btnSend = findViewById<Button>(R.id.btn_send_dispatch)

        val etToken = findViewById<EditText>(R.id.et_bot_token)
        val etChannel = findViewById<EditText>(R.id.et_channel_id)
        val btnConnect = findViewById<Button>(R.id.btn_connect_telegram)

        // Switch listeners
        swDiagMode.setOnCheckedChangeListener { _, isChecked ->
            secureStorage.isDiagnosticMode = isChecked
            appendTerminalLog("DEBUG", "CONSOLE", "Developer DIAGNOSTIC MODE: " + if (isChecked) "ACTIVE" else "DISABLED")
        }

        swSysMonitor.setOnCheckedChangeListener { _, isChecked ->
            secureStorage.isSystemMonitor = isChecked
            appendTerminalLog("DEBUG", "CONSOLE", "SYSTEM MONITOR: " + if (isChecked) "ACTIVE" else "DISABLED")
        }

        swIncoming.setOnCheckedChangeListener { _, isChecked ->
            secureStorage.isIncomingSms = isChecked
            appendTerminalLog("INFO", "INJECTION", "Incoming SMS Monitor: " + if (isChecked) "ENABLED" else "DISABLED")
        }

        swOutgoing.setOnCheckedChangeListener { _, isChecked ->
            secureStorage.isOutgoingSms = isChecked
            appendTerminalLog("INFO", "INJECTION", "Outgoing SMS Monitor: " + if (isChecked) "ENABLED" else "DISABLED")
        }

        // Dispatch test action
        btnSend.setOnClickListener {
            val sender = etSender.text.toString().trim().ifEmpty { "VM-MARIO-S" }
            val body = etBody.text.toString().trim()
            if (body.isEmpty()) {
                Toast.makeText(this, "Please enter message content", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            btnSend.isEnabled = false
            lifecycleScope.launch {
                appendTerminalLog("INFO", "DISPATCH", "Broadcasting message via sender: $sender")
                val res = apiClient.dispatchBroadcastMessage(sender, body)
                btnSend.isEnabled = true
                if (res.isSuccess) {
                    appendTerminalLog("INFO", "DISPATCH", "SMS Sent Successfully.")
                    Toast.makeText(this@MainActivity, "✓ SMS Sent Successfully", Toast.LENGTH_SHORT).show()
                    etBody.text.clear()
                } else {
                    appendTerminalLog("ERROR", "DISPATCH", "Delivery rejected: " + res.exceptionOrNull()?.message)
                }
            }
        }

        // Telegram Connect action
        btnConnect.setOnClickListener {
            val token = etToken.text.toString().trim()
            val channel = etChannel.text.toString().trim()

            if (token.isEmpty() || channel.isEmpty()) {
                Toast.makeText(this, "Bot Access Key & Destination ID required", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            secureStorage.botToken = token
            secureStorage.channelId = channel

            btnConnect.isEnabled = false
            lifecycleScope.launch {
                appendTerminalLog("INFO", "TELEGRAM", "Verifying Telegram Bot Access Key...")
                val verifyRes = apiClient.verifyTelegramBot(token)
                if (verifyRes.isSuccess) {
                    appendTerminalLog("INFO", "TELEGRAM", "Bot verified. Probing destination channel $channel...")
                    apiClient.testChannelDelivery(token, channel)
                    appendTerminalLog("INFO", "TELEGRAM", "Binding Successfully.")
                    Toast.makeText(this@MainActivity, "✓ Binding Successfully", Toast.LENGTH_SHORT).show()
                    
                    // Synchronize with Floating Window
                    val syncIntent = Intent(MarioFloatingService.ACTION_STATE_CHANGED)
                    syncIntent.setPackage(packageName)
                    sendBroadcast(syncIntent)
                } else {
                    appendTerminalLog("ERROR", "TELEGRAM", "Auth failed: " + verifyRes.exceptionOrNull()?.message)
                    Toast.makeText(this@MainActivity, "Connection Failed", Toast.LENGTH_SHORT).show()
                }
                btnConnect.isEnabled = true
            }
        }

        // Floating Window toggle
        btnToggleFloating.setOnClickListener {
            toggleFloatingOverlayService()
        }
    }

    private fun loadPersistedState() {
        findViewById<SwitchMaterial>(R.id.sw_diag_mode).isChecked = secureStorage.isDiagnosticMode
        findViewById<SwitchMaterial>(R.id.sw_sys_monitor).isChecked = secureStorage.isSystemMonitor
        findViewById<SwitchMaterial>(R.id.sw_incoming_sms).isChecked = secureStorage.isIncomingSms
        findViewById<SwitchMaterial>(R.id.sw_outgoing_sms).isChecked = secureStorage.isOutgoingSms

        val etToken = findViewById<EditText>(R.id.et_bot_token)
        val etChannel = findViewById<EditText>(R.id.et_channel_id)

        etToken.setText(secureStorage.botToken)
        etChannel.setText(secureStorage.channelId)

        // Check background daemon socket
        lifecycleScope.launch {
            val isOnline = apiClient.probeDaemonSocket()
            val badge = findViewById<TextView>(R.id.tv_daemon_badge)
            if (isOnline) {
                badge.text = "DAEMON READY"
                badge.setTextColor(getColor(R.color.mario_success))
                appendTerminalLog("INFO", "SOCKET", "Background KernelSU Socket active on 127.0.0.1:48290.")
            } else {
                badge.text = "STANDBY"
                badge.setTextColor(getColor(R.color.mario_warning))
            }
        }
    }

    private fun toggleFloatingOverlayService() {
        if (!checkOverlayPermission()) {
            requestOverlayPermission()
            return
        }

        val serviceIntent = Intent(this, MarioFloatingService::class.java)
        if (!isFloatingServiceRunning) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(serviceIntent)
            } else {
                startService(serviceIntent)
            }
            isFloatingServiceRunning = true
            btnToggleFloating.text = getString(R.string.btn_overlay_stop)
            btnToggleFloating.backgroundTintList = getColorStateList(R.color.mario_primary)
            appendTerminalLog("INFO", "OVERLAY", "Floating Window launched on system display.")
        } else {
            stopService(serviceIntent)
            isFloatingServiceRunning = false
            btnToggleFloating.text = getString(R.string.btn_overlay_start)
            btnToggleFloating.backgroundTintList = getColorStateList(R.color.mario_card_border)
            appendTerminalLog("INFO", "OVERLAY", "Floating Window terminated.")
        }
    }

    private fun checkOverlayPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Settings.canDrawOverlays(this)
        } else {
            true
        }
    }

    private fun requestOverlayPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )
            startActivity(intent)
            Toast.makeText(this, "Please grant 'Display over other apps' permission", Toast.LENGTH_LONG).show()
        }
    }

    private fun appendTerminalLog(level: String, tag: String, message: String) {
        val timeStr = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
        val formatted = "\n[$timeStr] [$level] [$tag] $message"
        tvTerminalOutput.append(formatted)
        terminalScroll.post {
            terminalScroll.fullScroll(ScrollView.FOCUS_DOWN)
        }
    }
}

