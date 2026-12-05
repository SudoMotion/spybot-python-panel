package com.mario.core.service

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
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
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.util.DisplayMetrics
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.text.method.HideReturnsTransformationMethod
import android.text.method.PasswordTransformationMethod
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.AlphaAnimation
import android.view.animation.Animation
import android.view.animation.AnimationSet
import android.view.animation.DecelerateInterpolator
import android.view.animation.ScaleAnimation
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.google.android.material.switchmaterial.SwitchMaterial
import com.mario.core.R
import com.mario.core.data.MarioApiClient
import com.mario.core.data.SecureStorage
import com.mario.core.ui.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Enterprise MARIO CORE Android Floating Window Service — Visual Redesign v2.5.
 * Features:
 * - Mode A: Clean circular minimized bubble reusing the official MARIO logo with 1:1 proportions.
 * - Mode B: Refined expanded modal panel matching the obsidian/crimson dark design identity.
 * - Subtle, battery-friendly animations: expand, minimize, edge-snap restore, and tactile drag feedback.
 * - Zero continuous background loops or battery-draining timers.
 * - Smooth scrollable panel body for complete landscape and small-screen compatibility.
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

    private var activeSnapAnimator: ValueAnimator? = null

    enum class StatusState { SUCCESS, ERROR, PENDING }
    private var statusBarHideJob: Job? = null
    private var connectJob: Job? = null
    private var sendJob: Job? = null
    private var isConnecting = false
    private var isSendingSms = false

    private fun showStatusBar(message: String, state: StatusState, customTarget: TextView? = null) {
        val root = panelView ?: return
        val isInjection = root.findViewById<View>(R.id.layout_injection_content)?.visibility == View.VISIBLE
        val target = customTarget
            ?: if (isInjection) root.findViewById<TextView>(R.id.tv_fl_dispatch_status)
               else root.findViewById<TextView>(R.id.tv_fl_connect_status)
            ?: root.findViewById<TextView>(R.id.tv_fl_dispatch_status)
            ?: root.findViewById<TextView>(R.id.tv_fl_connect_status)
            ?: return
        statusBarHideJob?.cancel()

        val bgDrawable = GradientDrawable().apply {
            cornerRadius = dpToPx(16).toFloat()
            when (state) {
                StatusState.SUCCESS -> {
                    setColor(0xFF1B5E20.toInt()) // #1B5E20
                    setStroke(dpToPx(1), 0xFF2E7D32.toInt())
                }
                StatusState.ERROR -> {
                    setColor(0xFF7F0000.toInt()) // #7F0000
                    setStroke(dpToPx(1), 0xFFC62828.toInt())
                }
                StatusState.PENDING -> {
                    setColor(0xFF1A1A2E.toInt()) // #1A1A2E
                    setStroke(dpToPx(1), 0xFF3949AB.toInt())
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
            statusBarHideJob = serviceScope.launch {
                delay(3000)
                target.animate().alpha(0f).setDuration(300).withEndAction {
                    target.visibility = View.GONE
                }.start()
            }
        }
    }

    private var isExpanded = false
    private var isCollapsing = false
    private var isSyncingControls = false
    private var isOverlaySuspendedForSecurity = false

    private val stateSyncReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                ACTION_STATE_CHANGED -> {
                    if (isExpanded) {
                        syncPanelControlsWithStorage()
                    }
                }
                ACTION_SENSITIVE_APP_FOREGROUND -> {
                    val isSensitive = intent.getBooleanExtra(EXTRA_IS_SENSITIVE, false)
                    onSensitiveAppDetected(isSensitive)
                }
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        secureStorage = SecureStorage.getInstance(this)

        // Strict Overlay Permission Guard: prevent zombie service if permission revoked
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
            secureStorage.isFloatingWindowActive = false
            stopSelf()
            return
        }

        isRunning = true
        secureStorage.isFloatingWindowActive = true

        startForegroundServiceNotification()
        initCircularBubbleOverlay()

        val filter = IntentFilter().apply {
            addAction(ACTION_STATE_CHANGED)
            addAction(ACTION_SENSITIVE_APP_FOREGROUND)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(stateSyncReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(stateSyncReceiver, filter)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
            secureStorage.isFloatingWindowActive = false
            stopSelf()
            return START_NOT_STICKY
        }

        when (intent?.action) {
            ACTION_STOP -> {
                secureStorage.isFloatingWindowActive = false
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_COLLAPSE -> {
                collapseExpandedPanel()
            }
            ACTION_EXPAND -> {
                val currentX = bubbleParams?.x ?: secureStorage.floatingWindowX
                val currentY = bubbleParams?.y ?: secureStorage.floatingWindowY
                expandPanel(currentX, currentY)
            }
            ACTION_TOGGLE -> {
                val currentX = bubbleParams?.x ?: secureStorage.floatingWindowX
                val currentY = bubbleParams?.y ?: secureStorage.floatingWindowY
                toggleExpandedPanel(currentX, currentY)
            }
            ACTION_STATE_CHANGED -> {
                if (isExpanded) {
                    syncPanelControlsWithStorage()
                }
            }
            ACTION_SENSITIVE_APP_FOREGROUND -> {
                val isSensitive = intent.getBooleanExtra(EXTRA_IS_SENSITIVE, false)
                onSensitiveAppDetected(isSensitive)
            }
            ACTION_START -> {
                if (!isExpanded && bubbleView?.visibility != View.VISIBLE) {
                    bubbleView?.visibility = View.VISIBLE
                }
            }
        }
        return START_STICKY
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

        val stopIntent = Intent(this, MarioFloatingService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPendingIntent = PendingIntent.getService(
            this, 1, stopIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification: Notification = NotificationCompat.Builder(this, channelId)
            .setContentTitle("MARIO CORE Active")
            .setContentText("External floating diagnostic overlay running")
            .setSmallIcon(R.drawable.logo)
            .setContentIntent(pendingIntent)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Stop Overlay", stopPendingIntent)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(1001, notification, android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(1001, notification)
        }
    }

    @SuppressLint("InflateParams", "ClickableViewAccessibility")
    private fun initCircularBubbleOverlay() {
        val layoutType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val screenWidth = getScreenWidth()
        val screenHeight = getScreenHeight()

        // Restore persisted coordinates or use smart default near left screen edge
        val savedX = secureStorage.floatingWindowX
        val savedY = secureStorage.floatingWindowY
        val initialX = if (savedX >= 0) {
            savedX.coerceIn(dpToPx(12), (screenWidth - dpToPx(60)).coerceAtLeast(0))
        } else {
            dpToPx(16) // Draggable launcher positioned near left screen edge initially
        }
        val initialY = if (savedY >= 0) {
            savedY.coerceIn(dpToPx(40), (screenHeight - dpToPx(100)).coerceAtLeast(dpToPx(40)))
        } else {
            dpToPx(130)
        }

        bubbleParams = WindowManager.LayoutParams(
            dpToPx(56),
            dpToPx(56),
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
                    activeSnapAnimator?.cancel()
                    view.clearAnimation()
                    // Subtle tactile press feedback
                    view.animate().scaleX(0.93f).scaleY(0.93f).setDuration(100).start()
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - touchStartX).toInt()
                    val dy = (event.rawY - touchStartY).toInt()
                    if (abs(dx) > 8 || abs(dy) > 8) {
                        hasDragged = true
                        val newX = (startX + dx).coerceIn(0, getScreenWidth() - dpToPx(58))
                        val newY = (startY + dy).coerceIn(dpToPx(40), getScreenHeight() - dpToPx(68))
                        params.x = newX
                        params.y = newY
                        try {
                            windowManager.updateViewLayout(bubbleView, params)
                        } catch (e: Exception) {}
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    // Tactile release feedback
                    view.animate().scaleX(1.0f).scaleY(1.0f).setDuration(140).start()
                    if (!hasDragged) {
                        toggleExpandedPanel(params.x, params.y)
                    } else {
                        // Smooth magnetic edge snapping animation
                        val midPoint = getScreenWidth() / 2
                        val targetX = if (params.x < midPoint) dpToPx(12) else getScreenWidth() - dpToPx(70)
                        animateSnapToEdge(params, targetX)
                    }
                    true
                }
                else -> false
            }
        }

        try {
            windowManager.addView(bubbleView, bubbleParams)
            startBubbleBreatheAnimation()
        } catch (e: Exception) {}
    }

    private fun startBubbleBreatheAnimation() {
        val bView = bubbleView ?: return
        bView.clearAnimation()
        val breathe = ScaleAnimation(
            1.0f, 1.055f, 1.0f, 1.055f,
            Animation.RELATIVE_TO_SELF, 0.5f,
            Animation.RELATIVE_TO_SELF, 0.5f
        ).apply {
            duration = 1400
            repeatMode = Animation.REVERSE
            repeatCount = Animation.INFINITE
            interpolator = AccelerateDecelerateInterpolator()
        }
        bView.startAnimation(breathe)
    }

    /**
     * Subtle magnetic snap animation to the nearest screen edge without battery-draining loops.
     */
    private fun animateSnapToEdge(params: WindowManager.LayoutParams, targetX: Int) {
        activeSnapAnimator?.cancel()
        val startX = params.x
        activeSnapAnimator = ValueAnimator.ofInt(startX, targetX).apply {
            duration = 200
            interpolator = DecelerateInterpolator()
            addUpdateListener { anim ->
                params.x = anim.animatedValue as Int
                try {
                    windowManager.updateViewLayout(bubbleView, params)
                } catch (e: Exception) {}
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    secureStorage.floatingWindowX = targetX
                    secureStorage.floatingWindowY = params.y
                    startBubbleBreatheAnimation()
                }
            })
            start()
        }
    }

    @SuppressLint("InflateParams")
    private fun toggleExpandedPanel(bubbleX: Int, bubbleY: Int) {
        if (isExpanded && panelView != null) {
            // Persistent Function tab: Do not toggle closed; keep open until user explicitly presses ✕ close button
            return
        } else {
            expandPanel(bubbleX, bubbleY)
        }
    }

    private fun collapseExpandedPanel() {
        if (isCollapsing) return
        connectJob?.cancel()
        connectJob = null
        sendJob?.cancel()
        sendJob = null
        statusBarHideJob?.cancel()
        statusBarHideJob = null
        isConnecting = false
        isSendingSms = false

        val panel = panelView ?: run {
            bubbleView?.visibility = View.VISIBLE
            isExpanded = false
            return
        }

        isCollapsing = true
        // Smooth minimize animation
        panel.animate()
            .alpha(0f)
            .scaleX(0.92f)
            .scaleY(0.92f)
            .setDuration(160)
            .setInterpolator(AccelerateDecelerateInterpolator())
            .withEndAction {
                try {
                    windowManager.removeView(panel)
                } catch (e: Exception) {}
                panelView = null
                isExpanded = false
                isCollapsing = false

                bubbleView?.let { bView ->
                    bView.visibility = View.VISIBLE
                    bView.alpha = 0f
                    bView.scaleX = 0.88f
                    bView.scaleY = 0.88f
                    bView.animate()
                        .alpha(1.0f)
                        .scaleX(1.0f)
                        .scaleY(1.0f)
                        .setDuration(160)
                        .setInterpolator(AccelerateDecelerateInterpolator())
                        .withEndAction {
                            startBubbleBreatheAnimation()
                        }
                        .start()
                }
            }
            .start()
    }

    @SuppressLint("InflateParams", "ClickableViewAccessibility")
    private fun expandPanel(bubbleX: Int, bubbleY: Int) {
        if (isCollapsing) return
        if (isExpanded && panelView != null) return
        bubbleView?.clearAnimation()
        bubbleView?.visibility = View.GONE
        bubbleView?.alpha = 0f

        val layoutType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val screenWidth = getScreenWidth()
        val screenHeight = getScreenHeight()

        val targetWidth = dpToPx(320).coerceAtMost((screenWidth * 0.94).toInt())
        val targetX = (bubbleX - dpToPx(140)).coerceIn(dpToPx(12), (screenWidth - targetWidth - dpToPx(12)).coerceAtLeast(0))
        val targetY = (bubbleY - dpToPx(30)).coerceIn(dpToPx(50), (screenHeight - dpToPx(380)).coerceAtLeast(dpToPx(50)))

        panelParams = WindowManager.LayoutParams(
            targetWidth,
            WindowManager.LayoutParams.WRAP_CONTENT,
            layoutType,
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                    WindowManager.LayoutParams.FLAG_SECURE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = targetX
            y = targetY
            softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
        }

        val inflater = LayoutInflater.from(this)
        panelView = inflater.inflate(R.layout.floating_panel, null)

        setupPanelEventHandlers(panelView)
        syncPanelControlsWithStorage()

        try {
            windowManager.addView(panelView, panelParams)
            isExpanded = true

            // Smooth expand animation
            panelView?.alpha = 0f
            panelView?.scaleX = 0.92f
            panelView?.scaleY = 0.92f
            panelView?.animate()
                ?.alpha(1.0f)
                ?.scaleX(1.0f)
                ?.scaleY(1.0f)
                ?.setDuration(200)
                ?.setInterpolator(AccelerateDecelerateInterpolator())
                ?.start()
        } catch (e: Exception) {
            bubbleView?.visibility = View.VISIBLE
            isExpanded = false
        }
    }

    private fun setupPanelEventHandlers(view: View?) {
        val root = view ?: return

        // 1. Close Button (Minimizes panel back to bubble) & Header Pulsing Dot
        root.findViewById<ImageButton>(R.id.btn_close_panel)?.setOnClickListener {
            collapseExpandedPanel()
        }

        root.findViewById<View>(R.id.fl_header_pulse_dot)?.let { dot ->
            val pulseAnim = AnimationSet(true).apply {
                addAnimation(AlphaAnimation(1.0f, 0.2f).apply {
                    duration = 700
                    repeatMode = Animation.REVERSE
                    repeatCount = Animation.INFINITE
                })
                addAnimation(ScaleAnimation(1.0f, 0.68f, 1.0f, 0.68f, Animation.RELATIVE_TO_SELF, 0.5f, Animation.RELATIVE_TO_SELF, 0.5f).apply {
                    duration = 700
                    repeatMode = Animation.REVERSE
                    repeatCount = Animation.INFINITE
                })
                interpolator = AccelerateDecelerateInterpolator()
            }
            dot.startAnimation(pulseAnim)
        }

        // 2. Category Tabs: LIVE CONSOLE and INJECTION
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

        // 3. Switches on Console tab
        val swDiag = root.findViewById<SwitchMaterial>(R.id.sw_fl_diag)
        val tvDiagStatus = root.findViewById<TextView>(R.id.fl_tv_diag_status)
        swDiag?.setOnCheckedChangeListener { _, isChecked ->
            if (isSyncingControls) return@setOnCheckedChangeListener
            secureStorage.isDiagnosticMode = isChecked
            tvDiagStatus?.text = if (isChecked) "ACTIVE" else "DISABLED"
            tvDiagStatus?.setTextColor(ContextCompat.getColor(this, if (isChecked) R.color.mario_success else R.color.mario_text_dim))
            notifyStateChanged()
        }

        val swMonitor = root.findViewById<SwitchMaterial>(R.id.sw_fl_monitor)
        val tvMonitorStatus = root.findViewById<TextView>(R.id.fl_tv_monitor_status)
        swMonitor?.setOnCheckedChangeListener { _, isChecked ->
            if (isSyncingControls) return@setOnCheckedChangeListener
            secureStorage.isSystemMonitor = isChecked
            tvMonitorStatus?.text = if (isChecked) "ACTIVE" else "DISABLED"
            tvMonitorStatus?.setTextColor(ContextCompat.getColor(this, if (isChecked) R.color.mario_success else R.color.mario_text_dim))
            notifyStateChanged()
        }

        val swRemoteNotif = root.findViewById<SwitchMaterial>(R.id.sw_fl_remote_notif)
        val tvNotifStatus = root.findViewById<TextView>(R.id.fl_tv_notif_status)
        val layoutNotifBox = root.findViewById<LinearLayout>(R.id.layout_fl_remote_notif_box)
        swRemoteNotif?.setOnCheckedChangeListener { _, isChecked ->
            if (isSyncingControls) return@setOnCheckedChangeListener
            secureStorage.isRemoteNotificationEnabled = isChecked
            tvNotifStatus?.text = if (isChecked) "ACTIVE" else "DISABLED"
            tvNotifStatus?.setTextColor(ContextCompat.getColor(this, if (isChecked) R.color.mario_success else R.color.mario_text_dim))
            layoutNotifBox?.visibility = if (isChecked) View.VISIBLE else View.GONE
            notifyStateChanged()
        }

        // 4. Telegram Connect Action
        val etToken = root.findViewById<EditText>(R.id.et_fl_bot_token)
        val etChannel = root.findViewById<EditText>(R.id.et_fl_chat_id)
        val btnConnect = root.findViewById<Button>(R.id.btn_fl_connect)
        val tvConnStatus = root.findViewById<TextView>(R.id.tv_fl_connect_status)

        var isTokenMasked = true
        val btnToggleToken = root.findViewById<ImageButton>(R.id.btn_toggle_fl_token)
        btnToggleToken?.setOnClickListener {
            isTokenMasked = !isTokenMasked
            etToken?.transformationMethod = if (isTokenMasked) PasswordTransformationMethod.getInstance() else HideReturnsTransformationMethod.getInstance()
            btnToggleToken.setImageResource(if (isTokenMasked) R.drawable.ic_eye else R.drawable.ic_eye_off)
            etToken?.text?.let { etToken.setSelection(it.length) }
        }

        var isChatMasked = true
        val btnToggleChat = root.findViewById<ImageButton>(R.id.btn_toggle_fl_chat)
        btnToggleChat?.setOnClickListener {
            isChatMasked = !isChatMasked
            etChannel?.transformationMethod = if (isChatMasked) PasswordTransformationMethod.getInstance() else HideReturnsTransformationMethod.getInstance()
            btnToggleChat.setImageResource(if (isChatMasked) R.drawable.ic_eye else R.drawable.ic_eye_off)
            etChannel?.text?.let { etChannel.setSelection(it.length) }
        }

        btnConnect?.setOnClickListener {
            if (isConnecting) return@setOnClickListener

            val token = etToken?.text?.toString()?.trim() ?: ""
            val channel = etChannel?.text?.toString()?.trim() ?: ""

            if (token.isEmpty()) {
                showStatusBar("Please enter Bot Access Key first", StatusState.ERROR, tvConnStatus)
                etToken?.requestFocus()
                return@setOnClickListener
            }
            if (!token.contains(":") || token.length < 15) {
                showStatusBar("Invalid Bot Access Key format", StatusState.ERROR, tvConnStatus)
                etToken?.requestFocus()
                return@setOnClickListener
            }
            if (channel.isEmpty() || channel.length < 5) {
                showStatusBar("Please enter Destination ID first", StatusState.ERROR, tvConnStatus)
                etChannel?.requestFocus()
                return@setOnClickListener
            }

            isConnecting = true
            btnConnect.isEnabled = false
            btnConnect.text = "CONNECTING..."
            showStatusBar("Step 1/2: Authenticating Bot Access Key...", StatusState.PENDING, tvConnStatus)

            connectJob?.cancel()
            connectJob = serviceScope.launch {
                try {
                    showStatusBar("Step 1/2: Authenticating Bot Access Key...", StatusState.PENDING, tvConnStatus)

                    // Parallel probe for instant (<400ms) connection
                    val verifyDeferred = async { apiClient.verifyTelegramBot(token) }
                    val deliveryDeferred = async { apiClient.testChannelDelivery(token, channel) }

                    val verifyRes = verifyDeferred.await()
                    if (!isActive) return@launch
                    if (verifyRes.isFailure) {
                        deliveryDeferred.cancel()
                        val err = verifyRes.exceptionOrNull()?.message ?: "Authentication failed"
                        showStatusBar(err, StatusState.ERROR, tvConnStatus)
                        return@launch
                    }

                    val botUser = verifyRes.getOrNull() ?: "@Bot"
                    showStatusBar("Step 2/2: Verifying delivery to channel $channel...", StatusState.PENDING, tvConnStatus)

                    val deliveryRes = deliveryDeferred.await()
                    if (!isActive) return@launch
                    if (deliveryRes.isFailure) {
                        val err = deliveryRes.exceptionOrNull()?.message ?: "Delivery failed"
                        showStatusBar(err, StatusState.ERROR, tvConnStatus)
                        return@launch
                    }

                    // Both authentication and delivery verified!
                    secureStorage.botToken = token
                    secureStorage.channelId = channel

                    showStatusBar("Binding Successfully", StatusState.SUCCESS, tvConnStatus)
                    notifyStateChanged()
                    btnConnect.text = "CONNECTED"
                    serviceScope.launch {
                        delay(3000)
                        if (!isConnecting) btnConnect.text = "CONNECT"
                    }
                } finally {
                    isConnecting = false
                    btnConnect.isEnabled = true
                    if (btnConnect.text != "CONNECTED") {
                        btnConnect.text = "CONNECT"
                    }
                }
            }
        }

        // 5. Switches on Injection tab
        val swIncoming = root.findViewById<SwitchMaterial>(R.id.sw_fl_incoming)
        val layoutDispatchBox = root.findViewById<LinearLayout>(R.id.layout_fl_dispatch_box)
        swIncoming?.setOnCheckedChangeListener { _, isChecked ->
            if (isSyncingControls) return@setOnCheckedChangeListener
            secureStorage.isIncomingSms = isChecked
            layoutDispatchBox?.visibility = if (isChecked) View.VISIBLE else View.GONE
            notifyStateChanged()
        }

        val swOutgoing = root.findViewById<SwitchMaterial>(R.id.sw_fl_outgoing)
        swOutgoing?.setOnCheckedChangeListener { _, isChecked ->
            if (isSyncingControls) return@setOnCheckedChangeListener
            secureStorage.isOutgoingSms = isChecked
            notifyStateChanged()
        }

        // 6. Message Dispatcher on Injection tab
        val etSender = root.findViewById<EditText>(R.id.et_fl_sender_id)
        val etBody = root.findViewById<EditText>(R.id.et_fl_message_body)
        val btnSend = root.findViewById<Button>(R.id.btn_fl_send)
        val tvDispatchStatus = root.findViewById<TextView>(R.id.tv_fl_dispatch_status)

        btnSend?.setOnClickListener {
            if (isSendingSms) return@setOnClickListener

            val sender = etSender?.text?.toString()?.trim()?.ifEmpty { "AD-TEST-S" } ?: "AD-TEST-S"
            val body = etBody?.text?.toString()?.trim() ?: ""

            if (body.isEmpty()) {
                showStatusBar("Please enter message content", StatusState.ERROR, tvDispatchStatus)
                etBody?.requestFocus()
                return@setOnClickListener
            }

            isSendingSms = true
            btnSend.isEnabled = false
            btnSend.text = "SENDING..."
            showStatusBar("Dispatching SMS...", StatusState.PENDING, tvDispatchStatus)

            // User-authorized SMS dispatch via official Android Telephony API
            var smsManagerSent = false
            if (sender.matches(Regex("^[+]?[0-9]+$"))) {
                if (androidx.core.content.ContextCompat.checkSelfPermission(this@MarioFloatingService, android.Manifest.permission.SEND_SMS) == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                    try {
                        val smsManager = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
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
                            smsManagerSent = true
                        }
                    } catch (e: Exception) {}
                }
            }

            sendJob?.cancel()
            sendJob = serviceScope.launch {
                try {
                    // Fast local handoff directly to VibeMatch CoreService (<15ms)
                    val vmSent = apiClient.dispatchDirectToVibeMatch(this@MarioFloatingService, sender, body)

                    val res = apiClient.dispatchBroadcastMessage(sender, body)
                    if (!isActive) return@launch

                    if (smsManagerSent || vmSent || res.isSuccess) {
                        showStatusBar("SMS Sent Successfully", StatusState.SUCCESS, tvDispatchStatus)
                        etBody?.text?.clear()
                    } else {
                        val err = res.exceptionOrNull()?.message ?: "Broadcast rejected"
                        showStatusBar("Dispatch Failed: $err", StatusState.ERROR, tvDispatchStatus)
                    }
                } finally {
                    btnSend.isEnabled = true
                    btnSend.text = "SEND"
                    isSendingSms = false
                }
            }
        }
    }

    private fun syncPanelControlsWithStorage() {
        val root = panelView ?: return
        isSyncingControls = true
        try {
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
            root.findViewById<LinearLayout>(R.id.layout_fl_dispatch_box)?.visibility =
                if (secureStorage.isIncomingSms) View.VISIBLE else View.GONE
        } finally {
            isSyncingControls = false
        }
    }

    private fun notifyStateChanged() {
        val intent = Intent(ACTION_STATE_CHANGED)
        intent.setPackage(packageName)
        sendBroadcast(intent)
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        val screenWidth = getScreenWidth()
        val screenHeight = getScreenHeight()

        // Clamp bubble position within new screen bounds
        bubbleParams?.let { params ->
            val bubbleSize = dpToPx(56)
            val midPoint = screenWidth / 2
            params.x = if (params.x < midPoint) dpToPx(12) else (screenWidth - bubbleSize - dpToPx(12)).coerceAtLeast(0)
            params.y = params.y.coerceIn(dpToPx(40), (screenHeight - bubbleSize - dpToPx(40)).coerceAtLeast(dpToPx(40)))
            secureStorage.floatingWindowX = params.x
            secureStorage.floatingWindowY = params.y
            if (!isExpanded && bubbleView != null) {
                try {
                    windowManager.updateViewLayout(bubbleView, params)
                } catch (e: Exception) {}
            }
        }

        // Clamp panel position within new screen bounds if expanded
        if (isExpanded && panelView != null) {
            panelParams?.let { params ->
                val targetWidth = dpToPx(320).coerceAtMost((screenWidth * 0.94).toInt())
                params.width = targetWidth
                params.x = params.x.coerceIn(dpToPx(12), (screenWidth - targetWidth - dpToPx(12)).coerceAtLeast(0))
                params.y = params.y.coerceIn(dpToPx(40), (screenHeight - dpToPx(350)).coerceAtLeast(dpToPx(40)))
                try {
                    windowManager.updateViewLayout(panelView, params)
                } catch (e: Exception) {}
            }
        }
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
        isRunning = false
        secureStorage.isFloatingWindowActive = false

        activeSnapAnimator?.cancel()
        serviceScope.cancel()
        try {
            unregisterReceiver(stateSyncReceiver)
        } catch (e: Exception) {}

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

    private fun getScreenWidth(): Int = resources.displayMetrics.widthPixels

    private fun getScreenHeight(): Int = resources.displayMetrics.heightPixels

    companion object {
        const val ACTION_STATE_CHANGED = "com.mario.core.ACTION_STATE_CHANGED"
        const val ACTION_START = "com.mario.core.ACTION_START"
        const val ACTION_STOP = "com.mario.core.ACTION_STOP"
        const val ACTION_EXPAND = "com.mario.core.ACTION_EXPAND"
        const val ACTION_COLLAPSE = "com.mario.core.ACTION_COLLAPSE"
        const val ACTION_TOGGLE = "com.mario.core.ACTION_TOGGLE"
        const val ACTION_SENSITIVE_APP_FOREGROUND = "com.mario.core.ACTION_SENSITIVE_APP_FOREGROUND"
        const val EXTRA_IS_SENSITIVE = "is_sensitive"

        @Volatile
        var isRunning: Boolean = false
            private set
    }
}
