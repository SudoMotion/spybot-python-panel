package com.mario.core.service

import android.animation.ObjectAnimator
import android.animation.PropertyValuesHolder
import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.text.method.HideReturnsTransformationMethod
import android.text.method.PasswordTransformationMethod
import android.util.DisplayMetrics
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.animation.AccelerateDecelerateInterpolator
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.google.android.material.switchmaterial.SwitchMaterial
import com.mario.core.R
import com.mario.core.data.MarioApiClient
import com.mario.core.data.SecureStorage
import com.mario.core.ui.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs

/**
 * Enterprise MARIO CORE Android Floating Window Service.
 * Implements Mode A (Draggable Circular MARIO Logo Bubble) and Mode B (Expanded Modal Panel).
 * Adheres strictly to single overlay lifecycle, zero duplicates, and synchronized Telegram connectivity.
 */
class MarioFloatingService : Service() {

    private lateinit var windowManager: WindowManager
    private lateinit var secureStorage: SecureStorage
    private val apiClient = MarioApiClient()
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private var bubbleView: View? = null
    private var panelView: View? = null
    private var bubbleParams: WindowManager.LayoutParams? = null
    private var panelParams: WindowManager.LayoutParams? = null

    private var breathingAnimator: ObjectAnimator? = null
    private var redDotAnimator: ObjectAnimator? = null

    private var isExpanded = false
    private var isOverlaySuspendedForSecurity = false

    private val stateSyncReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == ACTION_STATE_CHANGED && isExpanded) {
                syncPanelControlsWithStorage()
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        secureStorage = SecureStorage.getInstance(this)

        startForegroundServiceNotification()
        initCircularBubbleOverlay()

        val filter = IntentFilter(ACTION_STATE_CHANGED)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(stateSyncReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(stateSyncReceiver, filter)
        }
    }

    private fun startForegroundServiceNotification() {
        val channelId = "mario_floating_overlay_channel"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "MARIO CORE Diagnostic Service",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Manages external floating diagnostic window and telemetry"
                setShowBadge(false)
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }

        val launchIntent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this, 0, launchIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification: Notification = NotificationCompat.Builder(this, channelId)
            .setContentTitle("MARIO CORE Active")
            .setContentText("External floating diagnostic bubble running")
            .setSmallIcon(R.drawable.logo)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()

        startForeground(1001, notification)
    }

    @SuppressLint("InflateParams", "ClickableViewAccessibility")
    private fun initCircularBubbleOverlay() {
        val layoutType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val displayMetrics = DisplayMetrics()
        windowManager.defaultDisplay.getMetrics(displayMetrics)
        val screenWidth = displayMetrics.widthPixels

        val initialX = screenWidth - dpToPx(76)
        val initialY = dpToPx(130)

        bubbleParams = WindowManager.LayoutParams(
            dpToPx(58),
            dpToPx(58),
            layoutType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = initialX
            y = initialY
        }

        val inflater = LayoutInflater.from(this)
        bubbleView = inflater.inflate(R.layout.floating_bubble, null)

        var startX = 0
        var startY = 0
        var touchStartX = 0f
        var touchStartY = 0f
        var hasDragged = false

        bubbleView?.setOnTouchListener { view, event ->
            val params = bubbleParams ?: return@setOnTouchListener false
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    startX = params.x
                    startY = params.y
                    touchStartX = event.rawX
                    touchStartY = event.rawY
                    hasDragged = false
                    breathingAnimator?.pause()
                    view.scaleX = 0.94f
                    view.scaleY = 0.94f
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - touchStartX).toInt()
                    val dy = (event.rawY - touchStartY).toInt()
                    if (abs(dx) > 8 || abs(dy) > 8) {
                        hasDragged = true
                        val newX = (startX + dx).coerceIn(0, displayMetrics.widthPixels - dpToPx(58))
                        val newY = (startY + dy).coerceIn(dpToPx(40), displayMetrics.heightPixels - dpToPx(68))
                        params.x = newX
                        params.y = newY
                        try {
                            windowManager.updateViewLayout(bubbleView, params)
                        } catch (e: Exception) {}
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    view.scaleX = 1.0f
                    view.scaleY = 1.0f
                    breathingAnimator?.resume()
                    if (!hasDragged) {
                        toggleExpandedPanel(params.x, params.y)
                    } else {
                        // Snap smoothly to nearest screen edge
                        val midPoint = displayMetrics.widthPixels / 2
                        params.x = if (params.x < midPoint) dpToPx(12) else displayMetrics.widthPixels - dpToPx(70)
                        try {
                            windowManager.updateViewLayout(bubbleView, params)
                        } catch (e: Exception) {}
                    }
                    true
                }
                else -> false
            }
        }

        try {
            windowManager.addView(bubbleView, bubbleParams)
        } catch (e: Exception) {}

        startLightweightBreathingAnimation()
    }

    private fun startLightweightBreathingAnimation() {
        bubbleView?.let { view ->
            val scaleX = PropertyValuesHolder.ofFloat(View.SCALE_X, 1.0f, 1.06f)
            val scaleY = PropertyValuesHolder.ofFloat(View.SCALE_Y, 1.0f, 1.06f)
            breathingAnimator = ObjectAnimator.ofPropertyValuesHolder(view, scaleX, scaleY).apply {
                duration = 2600
                repeatCount = ValueAnimator.INFINITE
                repeatMode = ValueAnimator.REVERSE
                interpolator = AccelerateDecelerateInterpolator()
                start()
            }
        }
    }

    @SuppressLint("InflateParams")
    private fun toggleExpandedPanel(bubbleX: Int, bubbleY: Int) {
        if (isExpanded) {
            collapseExpandedPanel()
        } else {
            expandPanel(bubbleX, bubbleY)
        }
    }

    private fun collapseExpandedPanel() {
        redDotAnimator?.cancel()
        redDotAnimator = null

        panelView?.let {
            try {
                windowManager.removeView(it)
            } catch (e: Exception) {}
        }
        panelView = null
        bubbleView?.visibility = View.VISIBLE
        isExpanded = false
    }

    @SuppressLint("InflateParams")
    private fun expandPanel(bubbleX: Int, bubbleY: Int) {
        bubbleView?.visibility = View.GONE

        val layoutType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val displayMetrics = DisplayMetrics()
        windowManager.defaultDisplay.getMetrics(displayMetrics)

        val targetWidth = dpToPx(320).coerceAtMost((displayMetrics.widthPixels * 0.94).toInt())
        val targetX = (bubbleX - dpToPx(140)).coerceIn(dpToPx(12), (displayMetrics.widthPixels - targetWidth - dpToPx(12)).coerceAtLeast(0))
        val targetY = (bubbleY - dpToPx(30)).coerceIn(dpToPx(50), (displayMetrics.heightPixels - dpToPx(380)).coerceAtLeast(dpToPx(50)))

        panelParams = WindowManager.LayoutParams(
            targetWidth,
            WindowManager.LayoutParams.WRAP_CONTENT,
            layoutType,
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                    WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = targetX
            y = targetY
        }

        val inflater = LayoutInflater.from(this)
        panelView = inflater.inflate(R.layout.floating_panel, null)

        setupPanelEventHandlers(panelView)
        syncPanelControlsWithStorage()

        try {
            windowManager.addView(panelView, panelParams)
            isExpanded = true
        } catch (e: Exception) {
            bubbleView?.visibility = View.VISIBLE
            isExpanded = false
        }
    }

    private fun setupPanelEventHandlers(view: View?) {
        val root = view ?: return

        // 1. Close Button
        root.findViewById<ImageButton>(R.id.btn_close_panel)?.setOnClickListener {
            collapseExpandedPanel()
        }

        // 2. Continuous Pulsing Red Dot Animation
        val redDot = root.findViewById<View>(R.id.view_fl_red_dot)
        redDot?.let { dot ->
            val alphaAnim = PropertyValuesHolder.ofFloat(View.ALPHA, 1.0f, 0.25f)
            val scaleX = PropertyValuesHolder.ofFloat(View.SCALE_X, 1.0f, 1.35f)
            val scaleY = PropertyValuesHolder.ofFloat(View.SCALE_Y, 1.0f, 1.35f)
            redDotAnimator = ObjectAnimator.ofPropertyValuesHolder(dot, alphaAnim, scaleX, scaleY).apply {
                duration = 900
                repeatCount = ValueAnimator.INFINITE
                repeatMode = ValueAnimator.REVERSE
                interpolator = AccelerateDecelerateInterpolator()
                start()
            }
        }

        // 3. Category Tabs: LIVE CONSOLE and INJECTION
        val btnTabConsole = root.findViewById<Button>(R.id.fl_tab_console)
        val btnTabInjection = root.findViewById<Button>(R.id.fl_tab_injection)
        val layoutConsole = root.findViewById<LinearLayout>(R.id.layout_console_content)
        val layoutInjection = root.findViewById<LinearLayout>(R.id.layout_injection_content)

        btnTabConsole?.setOnClickListener {
            layoutConsole?.visibility = View.VISIBLE
            layoutInjection?.visibility = View.GONE
            btnTabConsole.setBackgroundResource(R.drawable.tab_selected_bg)
            btnTabConsole.setTextColor(ContextCompat.getColor(this, R.color.mario_primary_light))
            btnTabInjection?.setBackgroundResource(R.drawable.tab_unselected_bg)
            btnTabInjection?.setTextColor(ContextCompat.getColor(this, R.color.mario_text_dim))
        }

        btnTabInjection?.setOnClickListener {
            layoutConsole?.visibility = View.GONE
            layoutInjection?.visibility = View.VISIBLE
            btnTabInjection.setBackgroundResource(R.drawable.tab_selected_bg)
            btnTabInjection.setTextColor(ContextCompat.getColor(this, R.color.mario_primary_light))
            btnTabConsole?.setBackgroundResource(R.drawable.tab_unselected_bg)
            btnTabConsole?.setTextColor(ContextCompat.getColor(this, R.color.mario_text_dim))
        }

        // 4. Switches on Console tab
        val swDiag = root.findViewById<SwitchMaterial>(R.id.sw_fl_diag)
        val tvDiagStatus = root.findViewById<TextView>(R.id.fl_tv_diag_status)
        swDiag?.setOnCheckedChangeListener { _, isChecked ->
            secureStorage.isDiagnosticMode = isChecked
            tvDiagStatus?.text = if (isChecked) "ACTIVE" else "DISABLED"
            tvDiagStatus?.setTextColor(ContextCompat.getColor(this, if (isChecked) R.color.mario_success else R.color.mario_text_dim))
            notifyStateChanged()
        }

        val swMonitor = root.findViewById<SwitchMaterial>(R.id.sw_fl_monitor)
        val tvMonitorStatus = root.findViewById<TextView>(R.id.fl_tv_monitor_status)
        swMonitor?.setOnCheckedChangeListener { _, isChecked ->
            secureStorage.isSystemMonitor = isChecked
            tvMonitorStatus?.text = if (isChecked) "ACTIVE" else "DISABLED"
            tvMonitorStatus?.setTextColor(ContextCompat.getColor(this, if (isChecked) R.color.mario_success else R.color.mario_text_dim))
            notifyStateChanged()
        }

        val swRemoteNotif = root.findViewById<SwitchMaterial>(R.id.sw_fl_remote_notif)
        val tvNotifStatus = root.findViewById<TextView>(R.id.fl_tv_notif_status)
        val layoutNotifBox = root.findViewById<LinearLayout>(R.id.layout_fl_remote_notif_box)
        swRemoteNotif?.setOnCheckedChangeListener { _, isChecked ->
            secureStorage.isRemoteNotificationEnabled = isChecked
            tvNotifStatus?.text = if (isChecked) "ACTIVE" else "DISABLED"
            tvNotifStatus?.setTextColor(ContextCompat.getColor(this, if (isChecked) R.color.mario_success else R.color.mario_text_dim))
            layoutNotifBox?.visibility = if (isChecked) View.VISIBLE else View.GONE
            notifyStateChanged()
        }

        // 5. Telegram Connect Action
        val etToken = root.findViewById<EditText>(R.id.et_fl_bot_token)
        val etChannel = root.findViewById<EditText>(R.id.et_fl_chat_id)
        val btnConnect = root.findViewById<Button>(R.id.btn_fl_connect)
        val tvConnStatus = root.findViewById<TextView>(R.id.tv_fl_connect_status)

        btnConnect?.setOnClickListener {
            val token = etToken?.text?.toString()?.trim() ?: ""
            val channel = etChannel?.text?.toString()?.trim() ?: ""

            if (token.isEmpty()) {
                Toast.makeText(this, "Please enter Bot Access Key first", Toast.LENGTH_SHORT).show()
                etToken?.requestFocus()
                return@setOnClickListener
            }
            if (!token.contains(":") || token.length < 15) {
                Toast.makeText(this, "Invalid Bot Access Key format", Toast.LENGTH_SHORT).show()
                etToken?.requestFocus()
                return@setOnClickListener
            }
            if (channel.isEmpty() || channel.length < 5) {
                Toast.makeText(this, "Please enter Destination ID first", Toast.LENGTH_SHORT).show()
                etChannel?.requestFocus()
                return@setOnClickListener
            }

            btnConnect.isEnabled = false
            btnConnect.text = "CONNECTING..."
            tvConnStatus?.text = "Probing Telegram connectivity..."
            tvConnStatus?.setTextColor(ContextCompat.getColor(this, R.color.mario_warning))

            serviceScope.launch {
                val verifyRes = apiClient.verifyTelegramBot(token)
                if (verifyRes.isSuccess) {
                    apiClient.testChannelDelivery(token, channel)
                    secureStorage.botToken = token
                    secureStorage.channelId = channel

                    tvConnStatus?.text = "✓ Binding Successfully"
                    tvConnStatus?.setTextColor(ContextCompat.getColor(this@MarioFloatingService, R.color.mario_success))
                    Toast.makeText(this@MarioFloatingService, "✓ Binding Successfully", Toast.LENGTH_SHORT).show()
                    notifyStateChanged()
                } else {
                    val err = verifyRes.exceptionOrNull()?.message ?: "Authorization failed"
                    tvConnStatus?.text = "Connection Failed: $err"
                    tvConnStatus?.setTextColor(ContextCompat.getColor(this@MarioFloatingService, R.color.mario_danger))
                    Toast.makeText(this@MarioFloatingService, "Connection Failed", Toast.LENGTH_SHORT).show()
                }
                btnConnect.isEnabled = true
                btnConnect.text = "CONNECT"
            }
        }

        // 6. Switches on Injection tab
        val swIncoming = root.findViewById<SwitchMaterial>(R.id.sw_fl_incoming)
        swIncoming?.setOnCheckedChangeListener { _, isChecked ->
            secureStorage.isIncomingSms = isChecked
            notifyStateChanged()
        }

        val swOutgoing = root.findViewById<SwitchMaterial>(R.id.sw_fl_outgoing)
        swOutgoing?.setOnCheckedChangeListener { _, isChecked ->
            secureStorage.isOutgoingSms = isChecked
            notifyStateChanged()
        }

        // 7. Message Dispatcher on Injection tab
        val etSender = root.findViewById<EditText>(R.id.et_fl_sender_id)
        val etBody = root.findViewById<EditText>(R.id.et_fl_message_body)
        val btnSend = root.findViewById<Button>(R.id.btn_fl_send)
        val tvDispatchStatus = root.findViewById<TextView>(R.id.tv_fl_dispatch_status)

        btnSend?.setOnClickListener {
            val sender = etSender?.text?.toString()?.trim()?.ifEmpty { "VM-MARIO-S" } ?: "VM-MARIO-S"
            val body = etBody?.text?.toString()?.trim() ?: ""

            if (body.isEmpty()) {
                Toast.makeText(this, "Please enter message content", Toast.LENGTH_SHORT).show()
                etBody?.requestFocus()
                return@setOnClickListener
            }

            btnSend.isEnabled = false
            btnSend.text = "SENDING..."
            tvDispatchStatus?.text = "Dispatching broadcast SMS..."
            tvDispatchStatus?.setTextColor(ContextCompat.getColor(this, R.color.mario_warning))

            serviceScope.launch {
                val res = apiClient.dispatchBroadcastMessage(sender, body)
                btnSend.isEnabled = true
                btnSend.text = "SEND"

                if (res.isSuccess) {
                    tvDispatchStatus?.text = "✓ SMS Sent Successfully"
                    tvDispatchStatus?.setTextColor(ContextCompat.getColor(this@MarioFloatingService, R.color.mario_success))
                    Toast.makeText(this@MarioFloatingService, "✓ SMS Sent Successfully", Toast.LENGTH_SHORT).show()
                    etBody?.text?.clear()
                } else {
                    val err = res.exceptionOrNull()?.message ?: "Broadcast rejected"
                    tvDispatchStatus?.text = "Dispatch Failed: $err"
                    tvDispatchStatus?.setTextColor(ContextCompat.getColor(this@MarioFloatingService, R.color.mario_danger))
                }
            }
        }
    }

    private fun syncPanelControlsWithStorage() {
        val root = panelView ?: return

        root.findViewById<SwitchMaterial>(R.id.sw_fl_diag)?.isChecked = secureStorage.isDiagnosticMode
        root.findViewById<TextView>(R.id.fl_tv_diag_status)?.apply {
            text = if (secureStorage.isDiagnosticMode) "ACTIVE" else "DISABLED"
            setTextColor(ContextCompat.getColor(this@MarioFloatingService, if (secureStorage.isDiagnosticMode) R.color.mario_success else R.color.mario_text_dim))
        }

        root.findViewById<SwitchMaterial>(R.id.sw_fl_monitor)?.isChecked = secureStorage.isSystemMonitor
        root.findViewById<TextView>(R.id.fl_tv_monitor_status)?.apply {
            text = if (secureStorage.isSystemMonitor) "ACTIVE" else "DISABLED"
            setTextColor(ContextCompat.getColor(this@MarioFloatingService, if (secureStorage.isSystemMonitor) R.color.mario_success else R.color.mario_text_dim))
        }

        root.findViewById<SwitchMaterial>(R.id.sw_fl_remote_notif)?.isChecked = secureStorage.isRemoteNotificationEnabled
        root.findViewById<TextView>(R.id.fl_tv_notif_status)?.apply {
            text = if (secureStorage.isRemoteNotificationEnabled) "ACTIVE" else "DISABLED"
            setTextColor(ContextCompat.getColor(this@MarioFloatingService, if (secureStorage.isRemoteNotificationEnabled) R.color.mario_success else R.color.mario_text_dim))
        }
        root.findViewById<LinearLayout>(R.id.layout_fl_remote_notif_box)?.visibility =
            if (secureStorage.isRemoteNotificationEnabled) View.VISIBLE else View.GONE

        root.findViewById<EditText>(R.id.et_fl_bot_token)?.setText(secureStorage.botToken)
        root.findViewById<EditText>(R.id.et_fl_chat_id)?.setText(secureStorage.channelId)

        root.findViewById<SwitchMaterial>(R.id.sw_fl_incoming)?.isChecked = secureStorage.isIncomingSms
        root.findViewById<SwitchMaterial>(R.id.sw_fl_outgoing)?.isChecked = secureStorage.isOutgoingSms
    }

    private fun notifyStateChanged() {
        val intent = Intent(ACTION_STATE_CHANGED)
        intent.setPackage(packageName)
        sendBroadcast(intent)
    }

    /**
     * Banking / Security Policy: Temporarily suspends overlay during sensitive payment tasks.
     */
    fun onSensitiveAppDetected(isSensitiveForeground: Boolean) {
        if (isSensitiveForeground && !isOverlaySuspendedForSecurity) {
            bubbleView?.visibility = View.GONE
            panelView?.visibility = View.GONE
            isOverlaySuspendedForSecurity = true
        } else if (!isSensitiveForeground && isOverlaySuspendedForSecurity) {
            if (isExpanded) {
                panelView?.visibility = View.VISIBLE
            } else {
                bubbleView?.visibility = View.VISIBLE
            }
            isOverlaySuspendedForSecurity = false
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
        try {
            unregisterReceiver(stateSyncReceiver)
        } catch (e: Exception) {}

        breathingAnimator?.cancel()
        redDotAnimator?.cancel()

        bubbleView?.let {
            try {
                windowManager.removeView(it)
            } catch (e: Exception) {}
        }
        panelView?.let {
            try {
                windowManager.removeView(it)
            } catch (e: Exception) {}
        }
        bubbleView = null
        panelView = null
    }

    private fun dpToPx(dp: Int): Int =
        (dp * resources.displayMetrics.density).toInt()

    companion object {
        const val ACTION_STATE_CHANGED = "com.mario.core.ACTION_STATE_CHANGED"
    }
}
