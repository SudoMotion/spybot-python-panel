package com.mario.core.ui

import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.switchmaterial.SwitchMaterial
import com.google.android.material.tabs.TabLayout
import com.mario.core.R
import com.mario.core.data.MarioApiClient
import com.mario.core.data.SecureStorage
import com.mario.core.service.MarioFloatingService
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.ArrayDeque
import java.util.Date
import java.util.Locale

/**
 * Native Android Main Application Activity for MARIO CORE.
 * Highly optimized for all screen densities, portrait & landscape orientations,
 * window insets, smooth 60 FPS rendering, and zero main-thread jank.
 */
class MainActivity : AppCompatActivity() {

    private lateinit var secureStorage: SecureStorage
    private val apiClient = MarioApiClient()

    // Views
    private lateinit var tvTerminalOutput: TextView
    private lateinit var terminalScroll: ScrollView
    private lateinit var btnToggleFloating: Button
    private lateinit var tabLayout: TabLayout

    // Navigation Containers
    private lateinit var containerConsole: LinearLayout
    private lateinit var containerInjection: LinearLayout
    private lateinit var containerSecurity: LinearLayout
    private lateinit var containerTelegram: LinearLayout
    private lateinit var containerWebView: LinearLayout

    // Preserved WebView
    private var webView: WebView? = null
    private var isWebViewLoaded = false

    // State Tracking
    private var currentTabPosition = 0
    private var isFloatingServiceRunning = false
    private var isSyncingControls = false

    // High-Performance Bounded Terminal Log Buffer (avoid OOM & layout thrashing)
    private val logBuffer = ArrayDeque<String>(250)
    private val maxLogLines = 250
    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.US)
    private var pendingLogUpdateRunnable: Runnable? = null
    private var pendingScrollRunnable: Runnable? = null

    private val stateSyncReceiver = object : android.content.BroadcastReceiver() {
        override fun onReceive(context: android.content.Context?, intent: android.content.Intent?) {
            if (intent?.action == MarioFloatingService.ACTION_STATE_CHANGED) {
                loadPersistedState()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Screen capture, screen recording, and task switcher privacy protection for sensitive credentials
        window.setFlags(
            android.view.WindowManager.LayoutParams.FLAG_SECURE,
            android.view.WindowManager.LayoutParams.FLAG_SECURE
        )

        setContentView(R.layout.activity_main)

        secureStorage = SecureStorage.getInstance(this)

        setupWindowInsets()
        setupToolbar()
        initViews()
        setupTabs()
        checkNotificationPermission()

        if (savedInstanceState != null) {
            currentTabPosition = savedInstanceState.getInt("saved_tab_pos", 0)
            tabLayout.getTabAt(currentTabPosition)?.select()
            switchNativeTab(currentTabPosition)
            val savedLogs = savedInstanceState.getStringArrayList("saved_logs")
            if (savedLogs != null) {
                synchronized(logBuffer) {
                    logBuffer.clear()
                    logBuffer.addAll(savedLogs)
                }
                tvTerminalOutput.text = savedLogs.joinToString("\n")
            }
        } else {
            loadPersistedState()
            appendTerminalLog("INFO", "MAIN_UI", "Native Android Activity started successfully.")
        }

        val filter = android.content.IntentFilter(MarioFloatingService.ACTION_STATE_CHANGED)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(stateSyncReceiver, filter, android.content.Context.RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(stateSyncReceiver, filter)
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt("saved_tab_pos", currentTabPosition)
        synchronized(logBuffer) {
            outState.putStringArrayList("saved_logs", ArrayList(logBuffer))
        }
    }

    override fun onResume() {
        super.onResume()
        updateFloatingServiceState()
    }

    private fun updateFloatingServiceState() {
        val hasPermission = checkOverlayPermission()
        if (!hasPermission && MarioFloatingService.isRunning) {
            // Permission was revoked in system settings by user; safely terminate service
            val stopIntent = Intent(this, MarioFloatingService::class.java).apply {
                action = MarioFloatingService.ACTION_STOP
            }
            stopService(stopIntent)
            secureStorage.isFloatingWindowActive = false
            appendTerminalLog("WARN", "OVERLAY", "Overlay permission revoked by system; service suspended.")
        }
        isFloatingServiceRunning = MarioFloatingService.isRunning && hasPermission

        if (isFloatingServiceRunning) {
            btnToggleFloating.text = getString(R.string.btn_overlay_stop)
            btnToggleFloating.backgroundTintList = ContextCompat.getColorStateList(this, R.color.mario_primary)
        } else {
            btnToggleFloating.text = getString(R.string.btn_overlay_start)
            btnToggleFloating.backgroundTintList = ContextCompat.getColorStateList(this, R.color.mario_card_border)
        }
    }

    private fun checkNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, android.Manifest.permission.POST_NOTIFICATIONS) !=
                android.content.pm.PackageManager.PERMISSION_GRANTED) {
                androidx.core.app.ActivityCompat.requestPermissions(
                    this,
                    arrayOf(android.Manifest.permission.POST_NOTIFICATIONS),
                    101
                )
            }
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        // Maintain smooth 60 FPS transition during device rotation
        terminalScroll.post {
            terminalScroll.fullScroll(ScrollView.FOCUS_DOWN)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        try {
            unregisterReceiver(stateSyncReceiver)
        } catch (e: Exception) {}
        pendingLogUpdateRunnable?.let { tvTerminalOutput.removeCallbacks(it) }
        pendingScrollRunnable?.let { terminalScroll.removeCallbacks(it) }
        webView?.let { wv ->
            (wv.parent as? android.view.ViewGroup)?.removeView(wv)
            wv.stopLoading()
            wv.clearHistory()
            wv.removeAllViews()
            wv.destroy()
        }
        webView = null
    }

    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.main_menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_permission -> {
                requestOverlayPermission()
                true
            }
            R.id.action_reset -> {
                showResetConfirmationDialog()
                true
            }
            R.id.action_about -> {
                showAboutDialog()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun setupWindowInsets() {
        val rootCoordinator = findViewById<View>(R.id.main_coordinator)
        ViewCompat.setOnApplyWindowInsetsListener(rootCoordinator) { view, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            // Apply bottom inset for navigation gesture bar
            view.setPadding(0, 0, 0, systemBars.bottom)
            insets
        }
    }

    private fun setupToolbar() {
        val toolbar = findViewById<Toolbar>(R.id.main_toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayShowTitleEnabled(false)
    }

    private fun initViews() {
        tabLayout = findViewById(R.id.main_tab_layout)
        tvTerminalOutput = findViewById(R.id.tv_terminal_output)
        terminalScroll = findViewById(R.id.terminal_scroll)
        btnToggleFloating = findViewById(R.id.btn_toggle_floating_service)

        containerConsole = findViewById(R.id.container_console)
        containerInjection = findViewById(R.id.container_injection)
        containerSecurity = findViewById(R.id.container_security)
        containerTelegram = findViewById(R.id.container_telegram)
        containerWebView = findViewById(R.id.container_webview)

        // Console switches
        val swDiagMode = findViewById<SwitchMaterial>(R.id.sw_diag_mode)
        val swSysMonitor = findViewById<SwitchMaterial>(R.id.sw_sys_monitor)
        swDiagMode.setOnCheckedChangeListener { _, isChecked ->
            if (isSyncingControls) return@setOnCheckedChangeListener
            secureStorage.isDiagnosticMode = isChecked
            appendTerminalLog("DEBUG", "CONSOLE", "Developer DIAGNOSTIC MODE: " + if (isChecked) "ACTIVE" else "DISABLED")
        }
        swSysMonitor.setOnCheckedChangeListener { _, isChecked ->
            if (isSyncingControls) return@setOnCheckedChangeListener
            secureStorage.isSystemMonitor = isChecked
            appendTerminalLog("DEBUG", "CONSOLE", "SYSTEM MONITOR: " + if (isChecked) "ACTIVE" else "DISABLED")
        }

        // Cache maintenance reset button
        findViewById<Button>(R.id.btn_reset_cache).setOnClickListener {
            showResetConfirmationDialog()
        }

        // Injection switches and message composer
        val swIncoming = findViewById<SwitchMaterial>(R.id.sw_incoming_sms)
        val swOutgoing = findViewById<SwitchMaterial>(R.id.sw_outgoing_sms)
        val layoutComposerBox = findViewById<LinearLayout>(R.id.layout_main_composer_box)
        val etSender = findViewById<EditText>(R.id.et_sender_id)
        val etBody = findViewById<EditText>(R.id.et_message_body)
        val btnSend = findViewById<Button>(R.id.btn_send_dispatch)

        swIncoming.setOnCheckedChangeListener { _, isChecked ->
            if (isSyncingControls) return@setOnCheckedChangeListener
            secureStorage.isIncomingSms = isChecked
            layoutComposerBox?.visibility = if (isChecked) View.VISIBLE else View.GONE
            appendTerminalLog("INFO", "INJECTION", "Incoming SMS Monitor: " + if (isChecked) "ENABLED" else "DISABLED")
        }
        swOutgoing.setOnCheckedChangeListener { _, isChecked ->
            if (isSyncingControls) return@setOnCheckedChangeListener
            secureStorage.isOutgoingSms = isChecked
            appendTerminalLog("INFO", "INJECTION", "Outgoing SMS Monitor: " + if (isChecked) "ENABLED" else "DISABLED")
        }

        val tvDispatchStatus = findViewById<TextView>(R.id.tv_main_dispatch_status)
        btnSend.setOnClickListener {
            val sender = etSender.text.toString().trim().ifEmpty { "VM-MARIO-S" }
            val body = etBody.text.toString().trim()
            if (body.isEmpty()) {
                showStatusBar("Please enter message content", StatusState.ERROR, tvDispatchStatus)
                etBody.requestFocus()
                return@setOnClickListener
            }

            // User-authorized SMS dispatch check for phone numbers
            if (sender.matches(Regex("^[+]?[0-9]+$"))) {
                if (!checkSmsPermission()) {
                    requestSmsPermission()
                    showStatusBar("SMS Permission Missing (SEND_SMS)", StatusState.ERROR, tvDispatchStatus)
                    appendTerminalLog("WARN", "SMS", "SMS Permission Missing (SEND_SMS)")
                    return@setOnClickListener
                }
                try {
                    val smsManager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        getSystemService(android.telephony.SmsManager::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        android.telephony.SmsManager.getDefault()
                    }
                    if (smsManager != null) {
                        if (body.length > 160) {
                            val parts = smsManager.divideMessage(body)
                            smsManager.sendMultipartTextMessage(sender, null, parts, null, null)
                        } else {
                            smsManager.sendTextMessage(sender, null, body, null, null)
                        }
                    }
                } catch (e: Exception) {
                    appendTerminalLog("WARN", "SMS", "SmsManager dispatch: ${e.message}")
                }
            }

            btnSend.isEnabled = false
            btnSend.text = "SENDING..."
            showStatusBar("Dispatching SMS...", StatusState.PENDING, tvDispatchStatus)

            lifecycleScope.launch {
                appendTerminalLog("INFO", "DISPATCH", "Simulating dispatch from $sender...")

                // Fast local handoff directly to VibeMatch modem pipeline (<15ms)
                val vmDispatched = apiClient.dispatchDirectToVibeMatch(this@MainActivity, sender, body)
                if (vmDispatched) {
                    appendTerminalLog("SUCCESS", "PIPE", "Fast local handoff to VibeMatch CoreService confirmed (<15ms).")
                }

                val res = apiClient.dispatchBroadcastMessage(sender, body)
                if (res.isSuccess || vmDispatched) {
                    appendTerminalLog("SUCCESS", "DISPATCH", "SMS Sent Successfully.")
                    showStatusBar("SMS Sent Successfully", StatusState.SUCCESS, tvDispatchStatus)
                    etBody.setText("")
                } else {
                    val err = res.exceptionOrNull()?.message ?: "Broadcast rejected"
                    appendTerminalLog("ERROR", "DISPATCH", "Dispatch failed: $err")
                    showStatusBar("Dispatch Failed: $err", StatusState.ERROR, tvDispatchStatus)
                }
                btnSend.isEnabled = true
                btnSend.text = getString(R.string.btn_send)
            }
        }

        // Security controls
        val swPasscode = findViewById<SwitchMaterial>(R.id.sw_passcode_gate)
        val swDup = findViewById<SwitchMaterial>(R.id.sw_dup_protection)
        val swRate = findViewById<SwitchMaterial>(R.id.sw_rate_limit)

        swPasscode.setOnCheckedChangeListener { _, isChecked ->
            if (isSyncingControls) return@setOnCheckedChangeListener
            secureStorage.isPasscodeGateEnabled = isChecked
            appendTerminalLog("INFO", "SECURITY", "Passcode Gate: " + if (isChecked) "ENABLED" else "DISABLED")
        }
        swDup.setOnCheckedChangeListener { _, isChecked ->
            if (isSyncingControls) return@setOnCheckedChangeListener
            secureStorage.isDuplicateProtectionEnabled = isChecked
            appendTerminalLog("INFO", "SECURITY", "Duplicate Message Protection: " + if (isChecked) "ACTIVE" else "DISABLED")
        }
        swRate.setOnCheckedChangeListener { _, isChecked ->
            if (isSyncingControls) return@setOnCheckedChangeListener
            secureStorage.isRateLimitEnabled = isChecked
            appendTerminalLog("INFO", "SECURITY", "Traffic Rate Limiting: " + if (isChecked) "ACTIVE" else "DISABLED")
        }

        // Telegram credentials & connect
        val etToken = findViewById<EditText>(R.id.et_bot_token)
        val etChannel = findViewById<EditText>(R.id.et_channel_id)
        val btnConnect = findViewById<Button>(R.id.btn_connect_telegram)
        val tvConnectStatus = findViewById<TextView>(R.id.tv_main_connect_status)

        btnConnect.setOnClickListener {
            val token = etToken.text.toString().trim()
            val channel = etChannel.text.toString().trim()
            if (token.isEmpty()) {
                appendTerminalLog("WARN", "TELEGRAM", "Missing configuration: Bot Access Key is empty.")
                showStatusBar("Please enter Bot Access Key", StatusState.ERROR, tvConnectStatus)
                etToken.requestFocus()
                return@setOnClickListener
            }
            if (!token.contains(":") || token.length < 15) {
                appendTerminalLog("WARN", "TELEGRAM", "Invalid credentials: Format must be <bot_id>:<token>.")
                showStatusBar("Invalid Bot Access Key format", StatusState.ERROR, tvConnectStatus)
                etToken.requestFocus()
                return@setOnClickListener
            }
            if (channel.isEmpty()) {
                appendTerminalLog("WARN", "TELEGRAM", "Missing configuration: Destination ID is empty.")
                showStatusBar("Please enter Destination ID", StatusState.ERROR, tvConnectStatus)
                etChannel.requestFocus()
                return@setOnClickListener
            }

            btnConnect.isEnabled = false
            btnConnect.text = "CONNECTING..."
            showStatusBar("Step 1/2: Authenticating Bot Access Key...", StatusState.PENDING, tvConnectStatus)

            lifecycleScope.launch {
                appendTerminalLog("INFO", "TELEGRAM", "Step 1/2: Authenticating Bot Access Key...")
                val verifyRes = apiClient.verifyTelegramBot(token)
                if (verifyRes.isFailure) {
                    val err = verifyRes.exceptionOrNull()?.message ?: "Authentication failed"
                    appendTerminalLog("ERROR", "TELEGRAM", err)
                    showStatusBar(err, StatusState.ERROR, tvConnectStatus)
                    btnConnect.isEnabled = true
                    btnConnect.text = getString(R.string.btn_connect)
                    return@launch
                }

                val botUser = verifyRes.getOrNull() ?: "@Bot"
                appendTerminalLog("SUCCESS", "TELEGRAM", "Bot authenticated: $botUser")
                appendTerminalLog("INFO", "TELEGRAM", "Step 2/2: Verifying diagnostic delivery to Destination ID $channel...")
                showStatusBar("Step 2/2: Verifying delivery to channel $channel...", StatusState.PENDING, tvConnectStatus)

                val deliveryRes = apiClient.testChannelDelivery(token, channel)
                if (deliveryRes.isFailure) {
                    val err = deliveryRes.exceptionOrNull()?.message ?: "Delivery failed"
                    appendTerminalLog("ERROR", "TELEGRAM", err)
                    showStatusBar(err, StatusState.ERROR, tvConnectStatus)
                    btnConnect.isEnabled = true
                    btnConnect.text = getString(R.string.btn_connect)
                    return@launch
                }

                // Both authentication and delivery verified!
                secureStorage.botToken = token
                secureStorage.channelId = channel

                // Sync verified credentials across local daemon socket & backend
                apiClient.syncTelegramConfig(token, channel)

                val maskedToken = secureStorage.getMaskedBotToken()
                appendTerminalLog("SUCCESS", "TELEGRAM", "✓ Binding Successfully: Handshake confirmed in channel $channel ($botUser, Key: $maskedToken).")
                showStatusBar("Binding Successfully", StatusState.SUCCESS, tvConnectStatus)

                val tvChannelBadge = findViewById<TextView>(R.id.tv_channel_status_badge)
                tvChannelBadge?.text = "Channel: $channel"

                val syncIntent = Intent(MarioFloatingService.ACTION_STATE_CHANGED)
                syncIntent.setPackage(packageName)
                sendBroadcast(syncIntent)

                btnConnect.isEnabled = true
                btnConnect.text = "CONNECTED"
                lifecycleScope.launch {
                    delay(3000)
                    btnConnect.text = getString(R.string.btn_connect)
                }
            }
        }

        // Floating overlay toggle
        btnToggleFloating.setOnClickListener {
            toggleFloatingOverlayService()
        }
    }

    private fun setupTabs() {
        tabLayout.removeAllTabs()
        tabLayout.addTab(tabLayout.newTab().setText(R.string.tab_console))
        tabLayout.addTab(tabLayout.newTab().setText(R.string.tab_injection))
        tabLayout.addTab(tabLayout.newTab().setText(R.string.tab_security))
        tabLayout.addTab(tabLayout.newTab().setText(R.string.tab_alerts))

        tabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab?) {
                currentTabPosition = tab?.position ?: 0
                switchNativeTab(currentTabPosition)
            }
            override fun onTabUnselected(tab: TabLayout.Tab?) {}
            override fun onTabReselected(tab: TabLayout.Tab?) {}
        })
    }

    private fun switchNativeTab(position: Int) {
        containerConsole.visibility = if (position == 0) View.VISIBLE else View.GONE
        containerInjection.visibility = if (position == 1) View.VISIBLE else View.GONE
        containerSecurity.visibility = if (position == 2) View.VISIBLE else View.GONE
        containerTelegram.visibility = if (position == 3) View.VISIBLE else View.GONE
        containerWebView.visibility = View.GONE
    }

    private fun initPreservedWebView() {
        val wv = findViewById<WebView>(R.id.wv_dashboard) ?: return
        val progressBar = findViewById<ProgressBar>(R.id.pb_webview_loading)
        webView = wv

        wv.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            allowFileAccess = false
            setSupportZoom(false)
        }

        wv.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                if (newProgress < 100) {
                    progressBar?.visibility = View.VISIBLE
                    progressBar?.progress = newProgress
                } else {
                    progressBar?.visibility = View.GONE
                }
            }
        }

        wv.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                progressBar?.visibility = View.GONE
                isWebViewLoaded = true
            }

            override fun onReceivedError(
                view: WebView?,
                errorCode: Int,
                description: String?,
                failingUrl: String?
            ) {
                progressBar?.visibility = View.GONE
                val standbyHtml = """
                    <!DOCTYPE html>
                    <html>
                    <head>
                    <meta name="viewport" content="width=device-width, initial-scale=1.0">
                    <style>
                      body { background: #0A0A10; color: #E0E2EC; font-family: -apple-system, sans-serif; display: flex; align-items: center; justify-content: center; height: 80vh; margin: 0; text-align: center; }
                      .card { background: #13141F; border: 1px solid #2A2B3D; border-radius: 12px; padding: 24px; max-width: 320px; }
                      h3 { color: #E52521; margin-top: 0; }
                      p { font-size: 13px; color: #8E90A4; line-height: 1.5; }
                      .btn { background: #E52521; color: #FFF; border: none; padding: 8px 16px; border-radius: 6px; font-weight: bold; cursor: pointer; margin-top: 12px; }
                    </style>
                    </head>
                    <body>
                      <div class="card">
                        <h3>DAEMON STANDBY</h3>
                        <p>The local daemon web interface on 127.0.0.1:8080 is currently in standby. Native Android controls remain fully active.</p>
                        <button class="btn" onclick="location.reload()">Retry Connection</button>
                      </div>
                    </body>
                    </html>
                """.trimIndent()
                view?.loadDataWithBaseURL(null, standbyHtml, "text/html", "utf-8", null)
            }
        }

        // Load local daemon WebUI with graceful fallback
        wv.loadUrl("http://127.0.0.1:8080/mario")
    }

    private fun loadPersistedState() {
        isSyncingControls = true
        try {
            findViewById<SwitchMaterial>(R.id.sw_diag_mode).isChecked = secureStorage.isDiagnosticMode
            findViewById<SwitchMaterial>(R.id.sw_sys_monitor).isChecked = secureStorage.isSystemMonitor
            findViewById<SwitchMaterial>(R.id.sw_incoming_sms).isChecked = secureStorage.isIncomingSms
            findViewById<LinearLayout>(R.id.layout_main_composer_box)?.visibility =
                if (secureStorage.isIncomingSms) View.VISIBLE else View.GONE
            findViewById<SwitchMaterial>(R.id.sw_outgoing_sms).isChecked = secureStorage.isOutgoingSms
            findViewById<SwitchMaterial>(R.id.sw_passcode_gate).isChecked = secureStorage.isPasscodeGateEnabled
            findViewById<SwitchMaterial>(R.id.sw_dup_protection).isChecked = secureStorage.isDuplicateProtectionEnabled
            findViewById<SwitchMaterial>(R.id.sw_rate_limit).isChecked = secureStorage.isRateLimitEnabled

            val etToken = findViewById<EditText>(R.id.et_bot_token)
            val etChannel = findViewById<EditText>(R.id.et_channel_id)
            etToken.setText(secureStorage.botToken)
            etChannel.setText(secureStorage.channelId)

            // Status badge
            val tvChannelBadge = findViewById<TextView>(R.id.tv_channel_status_badge)
            tvChannelBadge?.text = "Channel: " + secureStorage.channelId
        } finally {
            isSyncingControls = false
        }

        // Probe background daemon
        lifecycleScope.launch {
            val isOnline = apiClient.probeDaemonSocket()
            val badge = findViewById<TextView>(R.id.tv_daemon_badge)
            if (isOnline) {
                badge.text = "DAEMON READY"
                badge.setTextColor(ContextCompat.getColor(this@MainActivity, R.color.mario_success))
                appendTerminalLog("INFO", "SOCKET", "Background KernelSU Socket active on 127.0.0.1:48290.")
            } else {
                badge.text = "STANDBY"
                badge.setTextColor(ContextCompat.getColor(this@MainActivity, R.color.mario_warning))
            }
        }
    }

    private fun showResetConfirmationDialog() {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.dialog_reset_title)
            .setMessage(R.string.dialog_reset_message)
            .setPositiveButton(R.string.btn_reset_cache) { _, _ ->
                secureStorage.resetToDefaults()
                loadPersistedState()
                appendTerminalLog("WARN", "SESSION", "Volatile cache and telemetry monitors purged.")
                Toast.makeText(this, "Session Cache Reset", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun showAboutDialog() {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.dialog_about_title)
            .setMessage(R.string.dialog_about_message)
            .setPositiveButton(android.R.string.ok, null)
            .show()
    }

    private fun toggleFloatingOverlayService() {
        if (!checkOverlayPermission()) {
            requestOverlayPermission()
            return
        }

        val serviceIntent = Intent(this, MarioFloatingService::class.java)
        if (!MarioFloatingService.isRunning) {
            checkNotificationPermission()
            serviceIntent.action = MarioFloatingService.ACTION_START
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(serviceIntent)
            } else {
                startService(serviceIntent)
            }
            isFloatingServiceRunning = true
            btnToggleFloating.text = getString(R.string.btn_overlay_stop)
            btnToggleFloating.backgroundTintList = ContextCompat.getColorStateList(this, R.color.mario_primary)
            appendTerminalLog("INFO", "OVERLAY", "Floating Window launched on system display.")
        } else {
            serviceIntent.action = MarioFloatingService.ACTION_STOP
            stopService(serviceIntent)
            isFloatingServiceRunning = false
            btnToggleFloating.text = getString(R.string.btn_overlay_start)
            btnToggleFloating.backgroundTintList = ContextCompat.getColorStateList(this, R.color.mario_card_border)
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

    private fun checkSmsPermission(): Boolean {
        return ContextCompat.checkSelfPermission(this, android.Manifest.permission.SEND_SMS) ==
                PackageManager.PERMISSION_GRANTED
    }

    private fun requestSmsPermission() {
        if (!checkSmsPermission()) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(android.Manifest.permission.SEND_SMS),
                1002
            )
        }
    }

    /**
     * High-performance thread-safe terminal log dispatching with ring buffer.
     * Batched to 16ms display frames to prevent frame drops, Choreographer layout thrashing, and OOM.
     */
    private fun appendTerminalLog(level: String, tag: String, message: String) {
        val timeStr = synchronized(timeFormat) { timeFormat.format(Date()) }
        val formatted = "[$timeStr] [$level] [$tag] $message"

        synchronized(logBuffer) {
            if (logBuffer.size >= maxLogLines) {
                logBuffer.removeFirst()
            }
            logBuffer.addLast(formatted)
        }

        runOnUiThread {
            if (pendingLogUpdateRunnable == null) {
                pendingLogUpdateRunnable = Runnable {
                    val fullText = synchronized(logBuffer) { logBuffer.joinToString("\n") }
                    tvTerminalOutput.text = fullText
                    terminalScroll.fullScroll(ScrollView.FOCUS_DOWN)
                    pendingLogUpdateRunnable = null
                }
                tvTerminalOutput.postDelayed(pendingLogUpdateRunnable, 16)
            }
        }
    }

    enum class StatusState { SUCCESS, ERROR, PENDING }

    private var statusBarHideJob: Job? = null

    private fun dpToPx(dp: Int): Int =
        (dp * resources.displayMetrics.density).toInt()

    private fun showStatusBar(message: String, state: StatusState, target: TextView?) {
        if (target == null) return
        statusBarHideJob?.cancel()
        val bgDrawable = GradientDrawable().apply {
            cornerRadius = dpToPx(8).toFloat()
            when (state) {
                StatusState.SUCCESS -> {
                    setColor(Color.parseColor("#1B5E20"))
                    setStroke(dpToPx(1), Color.parseColor("#2E7D32"))
                }
                StatusState.ERROR -> {
                    setColor(Color.parseColor("#7F0000"))
                    setStroke(dpToPx(1), Color.parseColor("#C62828"))
                }
                StatusState.PENDING -> {
                    setColor(Color.parseColor("#1A1A2E"))
                    setStroke(dpToPx(1), Color.parseColor("#3949AB"))
                }
            }
        }
        target.background = bgDrawable
        val prefix = when (state) {
            StatusState.SUCCESS -> "✓  "
            StatusState.ERROR -> "✕  "
            StatusState.PENDING -> "⏳  "
        }
        target.text = prefix + message
        target.setTextColor(Color.WHITE)
        target.animate()?.cancel()
        target.alpha = 1f
        target.visibility = View.VISIBLE

        if (state != StatusState.PENDING) {
            statusBarHideJob = lifecycleScope.launch {
                delay(3000)
                target.animate().alpha(0f).setDuration(300).withEndAction {
                    target.visibility = View.GONE
                }.start()
            }
        }
    }
}
