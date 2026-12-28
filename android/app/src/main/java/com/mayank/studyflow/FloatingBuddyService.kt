package com.mayank.studyflow

import android.annotation.SuppressLint
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.abs

/**
 * Lightweight draggable edge-docked Floating Study Buddy hover timer overlay.
 * - Requires optional SYSTEM_ALERT_WINDOW permission (safely no-ops if revoked/denied).
 * - Displays the glossy Study Buddy mascot with a live countdown/count-up pill.
 * - Clicking Pause freezes the timer cleanly WITHOUT dismissing the Study Buddy.
 * - Dragging downward reveals a circular bottom `×` dismiss zone to remove it from the screen.
 * - Tapping expands a compact Liquid Glass mini-card with Studied/Remaining, Pause/Resume
 *   (hidden in Strict Mode), Back to StudyFlow, and Close.
 */
class FloatingBuddyService : Service() {

    private var windowManager: WindowManager? = null
    private var rootView: LinearLayout? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private var expandedCard: LinearLayout? = null
    private var pillTimeText: TextView? = null
    private var pillBgDrawable: GradientDrawable? = null
    private var cardStudiedText: TextView? = null
    private var cardRemainingText: TextView? = null
    private var pauseResumeButton: TextView? = null

    // Messenger-style bottom circular "×" dismiss target shown only while dragging
    private var dismissZoneView: FrameLayout? = null
    private var dismissCircleView: FrameLayout? = null
    private var dismissCircleBg: GradientDrawable? = null
    private var dismissHighlighted = false

    private val handler = Handler(Looper.getMainLooper())
    private var isExpanded = false
    private var dockedRight = true

    private var isRunning = false
    private var isCountUp = false
    private var strictModeEnabled = false
    private var totalSeconds = 1500
    private var anchorRemainingSeconds = 1500
    private var anchorElapsedSeconds = 0
    private var endEpochMs = 0L
    private var startEpochMs = 0L
    private var skinId = "classic"
    private var isDark = false

    private val tickRunnable = object : Runnable {
        override fun run() {
            if (isRunning && !isCountUp && endEpochMs > 0L && System.currentTimeMillis() >= endEpochMs) {
                isRunning = false
                removeOverlay()
                stopSelf()
                return
            }
            updateTimeLabels()
            if (isRunning) {
                handler.postDelayed(this, 1_000L)
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                removeOverlay()
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_START, ACTION_UPDATE -> {
                if (!PermissionsHelper.hasOverlay(this)) {
                    removeOverlay()
                    stopSelf()
                    return START_NOT_STICKY
                }
                val incomingRunning = intent.getBooleanExtra(EXTRA_IS_RUNNING, true)
                val keepWhenPaused = intent.getBooleanExtra(EXTRA_KEEP_WHEN_PAUSED, rootView != null)
                if (!incomingRunning && !keepWhenPaused && rootView == null) {
                    handler.removeCallbacks(tickRunnable)
                    removeOverlay()
                    stopSelf()
                    return START_NOT_STICKY
                }

                isRunning = incomingRunning
                isCountUp = intent.getBooleanExtra(EXTRA_IS_COUNT_UP, false)
                strictModeEnabled = intent.getBooleanExtra(EXTRA_STRICT_MODE, false)
                totalSeconds = intent.getIntExtra(EXTRA_TOTAL_SECONDS, 1500).coerceAtLeast(60)
                anchorRemainingSeconds = intent.getIntExtra(EXTRA_REMAINING_SECONDS, totalSeconds).coerceAtLeast(0)
                anchorElapsedSeconds = intent.getIntExtra(EXTRA_ELAPSED_SECONDS, 0).coerceAtLeast(0)
                endEpochMs = if (isRunning) intent.getLongExtra(EXTRA_END_EPOCH_MS, 0L) else 0L
                startEpochMs = if (isRunning) intent.getLongExtra(EXTRA_START_EPOCH_MS, 0L) else 0L
                skinId = intent.getStringExtra(EXTRA_SKIN_ID).orEmpty().ifBlank { "classic" }
                isDark = intent.getBooleanExtra(EXTRA_IS_DARK, false)

                if (rootView == null) {
                    createAndAttachOverlay()
                } else {
                    refreshPauseButton()
                    updateTimeLabels()
                }
                handler.removeCallbacks(tickRunnable)
                if (isRunning) {
                    handler.post(tickRunnable)
                }
            }
        }
        return START_NOT_STICKY
    }

    private fun overlayWindowType(): Int = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
    } else {
        @Suppress("DEPRECATION")
        WindowManager.LayoutParams.TYPE_PHONE
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun createAndAttachOverlay() {
        try {
            val wm = getSystemService(Context.WINDOW_SERVICE) as? WindowManager ?: return
            windowManager = wm
            val dm = resources.displayMetrics
            val screenWidth = dm.widthPixels
            val screenHeight = dm.heightPixels

            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                overlayWindowType(),
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.START
                x = (screenWidth - dp(86)).coerceAtLeast(0)
                y = (screenHeight * 0.34f).toInt().coerceAtLeast(dp(80))
            }
            layoutParams = params

            val container = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                alpha = 0.90f
            }

            // Expanded compact Liquid Glass mini-card
            val card = buildMiniCard().apply {
                visibility = View.GONE
            }
            expandedCard = card

            // Floating Study Buddy bubble + live countdown pill
            val bubbleCol = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
                setPadding(dp(2), dp(2), dp(2), dp(2))
            }

            val buddyFrame = FrameLayout(this).apply {
                val size = dp(58)
                layoutParams = LinearLayout.LayoutParams(size, size)
                elevation = dp(8).toFloat()
            }
            val mascotView = BuddyMascotOverlayView(this, skinId)
            buddyFrame.addView(
                mascotView,
                FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT
                )
            )
            bubbleCol.addView(buddyFrame)

            val pillBg = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(50).toFloat()
                setColor(Color.parseColor("#E11D48"))
                setStroke(dp(1), Color.parseColor("#80FFFFFF"))
            }
            pillBgDrawable = pillBg
            val pill = TextView(this).apply {
                background = pillBg
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f)
                typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
                setPadding(dp(8), dp(2), dp(8), dp(2))
                elevation = dp(6).toFloat()
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    topMargin = -dp(6)
                }
            }
            pillTimeText = pill
            bubbleCol.addView(pill)

            // Drag freely, show bottom "×" dismiss target while dragging, drop to remove
            var downRawX = 0f
            var downRawY = 0f
            var startX = 0
            var startY = 0
            var moved = false
            val touchSlop = dp(8)

            bubbleCol.setOnTouchListener { _, event ->
                val p = layoutParams ?: return@setOnTouchListener false
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        downRawX = event.rawX
                        downRawY = event.rawY
                        startX = p.x
                        startY = p.y
                        moved = false
                        container.alpha = 1f
                        true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val dx = (event.rawX - downRawX).toInt()
                        val dy = (event.rawY - downRawY).toInt()
                        if (!moved && (abs(dx) > touchSlop || abs(dy) > touchSlop)) {
                            moved = true
                            showDismissZone()
                        }
                        if (moved) {
                            val maxW = (screenWidth - dp(72)).coerceAtLeast(0)
                            val maxH = (screenHeight - dp(84)).coerceAtLeast(dp(48))
                            p.x = (startX + dx).coerceIn(0, maxW)
                            p.y = (startY + dy).coerceIn(dp(40), maxH)
                            runCatching {
                                if (container.isAttachedToWindow) {
                                    wm.updateViewLayout(container, p)
                                }
                            }
                            val overDismiss = isOverDismissZone(event.rawX, event.rawY, screenWidth, screenHeight)
                            updateDismissHighlight(overDismiss)
                        }
                        true
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        val dropToDismiss = moved &&
                            event.actionMasked == MotionEvent.ACTION_UP &&
                            isOverDismissZone(event.rawX, event.rawY, screenWidth, screenHeight)
                        hideDismissZone()
                        if (dropToDismiss) {
                            removeOverlay()
                            stopSelf()
                            return@setOnTouchListener true
                        }
                        if (!moved) {
                            toggleExpanded()
                        } else {
                            val midX = screenWidth / 2
                            dockedRight = (p.x + dp(30)) >= midX
                            if (!isExpanded) {
                                p.x = if (dockedRight) (screenWidth - dp(74)).coerceAtLeast(0) else dp(4)
                                runCatching {
                                    if (container.isAttachedToWindow) {
                                        wm.updateViewLayout(container, p)
                                    }
                                }
                            }
                        }
                        container.alpha = if (isExpanded) 1f else 0.90f
                        true
                    }
                    else -> false
                }
            }

            container.addView(card)
            container.addView(bubbleCol)

            rootView = container
            wm.addView(container, params)
            refreshPauseButton()
            updateTimeLabels()
        } catch (_: Throwable) {
            removeOverlay()
            stopSelf()
        }
    }

    private fun isOverDismissZone(rawX: Float, rawY: Float, screenWidth: Int, screenHeight: Int): Boolean {
        val centerX = screenWidth / 2f
        val zoneTop = screenHeight - dp(156).toFloat()
        val dx = abs(rawX - centerX)
        return rawY >= zoneTop && dx <= dp(96).toFloat()
    }

    private fun showDismissZone() {
        val wm = windowManager ?: return
        if (dismissZoneView != null) {
            dismissZoneView?.visibility = View.VISIBLE
            return
        }
        runCatching {
            val zoneRoot = FrameLayout(this)
            val circleSize = dp(60)
            val circleBg = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#CC0F172A"))
                setStroke(dp(2), Color.parseColor("#99FFFFFF"))
            }
            dismissCircleBg = circleBg
            val circle = FrameLayout(this).apply {
                background = circleBg
                elevation = dp(10).toFloat()
                layoutParams = FrameLayout.LayoutParams(circleSize, circleSize, Gravity.CENTER)
            }
            val closeIcon = TextView(this).apply {
                text = "×"
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 28f)
                typeface = Typeface.create("sans-serif", Typeface.NORMAL)
                gravity = Gravity.CENTER
                includeFontPadding = false
                layoutParams = FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT
                )
            }
            circle.addView(closeIcon)
            dismissCircleView = circle

            val label = TextView(this).apply {
                text = "Remove"
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
                typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
                setShadowLayer(dp(4).toFloat(), 0f, dp(1).toFloat(), Color.parseColor("#B0000000"))
                gravity = Gravity.CENTER_HORIZONTAL
            }

            val wrapper = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
                addView(circle)
                addView(
                    label,
                    LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { topMargin = dp(6) }
                )
            }
            zoneRoot.addView(
                wrapper,
                FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    Gravity.CENTER
                )
            )

            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                overlayWindowType(),
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
                y = dp(42)
            }
            dismissZoneView = zoneRoot
            dismissHighlighted = false
            wm.addView(zoneRoot, params)
        }
    }

    private fun updateDismissHighlight(highlight: Boolean) {
        if (highlight == dismissHighlighted) return
        dismissHighlighted = highlight
        val circle = dismissCircleView ?: return
        val bg = dismissCircleBg ?: return
        runCatching {
            if (highlight) {
                bg.setColor(Color.parseColor("#E6E11D48"))
                bg.setStroke(dp(2), Color.WHITE)
                circle.animate().scaleX(1.22f).scaleY(1.22f).setDuration(120L).start()
            } else {
                bg.setColor(Color.parseColor("#CC0F172A"))
                bg.setStroke(dp(2), Color.parseColor("#99FFFFFF"))
                circle.animate().scaleX(1f).scaleY(1f).setDuration(120L).start()
            }
        }
    }

    private fun hideDismissZone() {
        val zone = dismissZoneView
        dismissZoneView = null
        dismissCircleView = null
        dismissCircleBg = null
        dismissHighlighted = false
        if (zone != null) {
            runCatching {
                if (zone.isAttachedToWindow) {
                    windowManager?.removeViewImmediate(zone)
                }
            }
        }
    }

    private fun buildMiniCard(): LinearLayout {
        val bgColor = if (isDark) Color.parseColor("#EB0F172A") else Color.parseColor("#F5FFFFFF")
        val strokeColor = if (isDark) Color.parseColor("#4DFFFFFF") else Color.parseColor("#FFE4E6")
        val primaryText = if (isDark) Color.WHITE else Color.parseColor("#0F172A")
        val secondaryText = if (isDark) Color.parseColor("#CBD5E1") else Color.parseColor("#475569")

        val cardBg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(20).toFloat()
            setColor(bgColor)
            setStroke(dp(1), strokeColor)
        }

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = cardBg
            setPadding(dp(14), dp(12), dp(14), dp(12))
            elevation = dp(12).toFloat()
            layoutParams = LinearLayout.LayoutParams(dp(208), LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                marginEnd = dp(8)
                marginStart = dp(4)
            }
        }

        // Top header row: Title + Close/Hide icon
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val titleView = TextView(this).apply {
            text = "Study Buddy"
            setTextColor(primaryText)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val closeBtn = ImageView(this).apply {
            setImageResource(android.R.drawable.ic_menu_close_clear_cancel)
            setColorFilter(secondaryText)
            setPadding(dp(4), dp(4), dp(4), dp(4))
            layoutParams = LinearLayout.LayoutParams(dp(24), dp(24))
            setOnClickListener {
                removeOverlay()
                stopSelf()
            }
        }
        header.addView(titleView)
        header.addView(closeBtn)
        card.addView(header)

        // Metrics row: Studied so far & Remaining
        val metrics = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(6), 0, dp(10))
        }
        val studiedTv = TextView(this).apply {
            setTextColor(secondaryText)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
        }
        val remainingTv = TextView(this).apply {
            setTextColor(primaryText)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            setPadding(0, dp(2), 0, 0)
        }
        cardStudiedText = studiedTv
        cardRemainingText = remainingTv
        metrics.addView(studiedTv)
        metrics.addView(remainingTv)
        card.addView(metrics)

        // Pause / Resume button (AUTOMATICALLY HIDDEN in Strict Mode; NEVER hides the Study Buddy!)
        val pauseBg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(50).toFloat()
            setColor(if (isDark) Color.parseColor("#26FFFFFF") else Color.parseColor("#FFF1F2"))
            setStroke(dp(1), if (isDark) Color.parseColor("#40FFFFFF") else Color.parseColor("#FECDD3"))
        }
        val pauseBtn = TextView(this).apply {
            background = pauseBg
            gravity = Gravity.CENTER
            setTextColor(if (isDark) Color.WHITE else Color.parseColor("#E11D48"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            setPadding(dp(12), dp(7), dp(12), dp(7))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(6)
            }
            setOnClickListener {
                if (strictModeEnabled) return@setOnClickListener
                runCatching {
                    sendBroadcast(
                        Intent(ACTION_TOGGLE_PAUSE).apply {
                            setPackage(packageName)
                        }
                    )
                }
            }
        }
        pauseResumeButton = pauseBtn
        card.addView(pauseBtn)

        // "Back to StudyFlow" primary crimson pill
        val backBg = GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,
            intArrayOf(Color.parseColor("#E11D48"), Color.parseColor("#F43F5E"))
        ).apply {
            cornerRadius = dp(50).toFloat()
        }
        val backBtn = TextView(this).apply {
            text = "Back to StudyFlow"
            background = backBg
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            setPadding(dp(12), dp(8), dp(12), dp(8))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            setOnClickListener {
                val openIntent = Intent(this@FloatingBuddyService, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
                runCatching { startActivity(openIntent) }
                removeOverlay()
                stopSelf()
            }
        }
        card.addView(backBtn)

        return card
    }

    private fun toggleExpanded() {
        val card = expandedCard ?: return
        val container = rootView ?: return
        val p = layoutParams ?: return
        val wm = windowManager ?: return
        isExpanded = !isExpanded
        card.visibility = if (isExpanded) View.VISIBLE else View.GONE
        container.alpha = if (isExpanded) 1f else 0.90f
        val dm = resources.displayMetrics
        if (isExpanded) {
            p.x = (dm.widthPixels - dp(292)).coerceAtLeast(dp(8))
        } else {
            p.x = if (dockedRight) (dm.widthPixels - dp(74)).coerceAtLeast(0) else dp(4)
        }
        refreshPauseButton()
        updateTimeLabels()
        runCatching {
            if (container.isAttachedToWindow) {
                wm.updateViewLayout(container, p)
            }
        }
    }

    private fun refreshPauseButton() {
        val btn = pauseResumeButton ?: return
        if (strictModeEnabled) {
            btn.visibility = View.GONE
        } else {
            btn.visibility = View.VISIBLE
            btn.text = if (isRunning) "Pause" else "Resume"
        }
        pillBgDrawable?.setColor(
            if (isRunning) Color.parseColor("#E11D48") else Color.parseColor("#64748B")
        )
    }

    private fun updateTimeLabels() {
        val now = System.currentTimeMillis()
        val displaySecs: Int
        val elapsedSecs: Int
        if (isCountUp) {
            elapsedSecs = if (isRunning && startEpochMs > 0L) {
                ((now - startEpochMs) / 1_000L).toInt().coerceAtLeast(0)
            } else {
                anchorElapsedSeconds
            }
            displaySecs = elapsedSecs
        } else {
            displaySecs = if (isRunning && endEpochMs > 0L) {
                ((endEpochMs - now + 999L) / 1_000L).toInt().coerceAtLeast(0)
            } else {
                anchorRemainingSeconds
            }
            elapsedSecs = (totalSeconds - displaySecs).coerceAtLeast(0)
        }

        val minsStudied = elapsedSecs / 60
        val formatted = formatSeconds(displaySecs)
        pillTimeText?.text = if (isRunning) formatted else "|| $formatted"
        cardStudiedText?.text = "Studied: ${minsStudied}m"
        cardRemainingText?.text = when {
            !isRunning -> "Paused · $formatted"
            isCountUp -> "Elapsed · $formatted"
            else -> "Remaining · $formatted"
        }
    }

    private fun formatSeconds(secs: Int): String {
        val safe = secs.coerceAtLeast(0)
        val h = safe / 3600
        val m = (safe % 3600) / 60
        val s = safe % 60
        return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
    }

    private fun dp(value: Int): Int =
        TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            resources.displayMetrics
        ).toInt()

    private fun removeOverlay() {
        handler.removeCallbacks(tickRunnable)
        hideDismissZone()
        val view = rootView
        rootView = null
        expandedCard = null
        pillTimeText = null
        pillBgDrawable = null
        cardStudiedText = null
        cardRemainingText = null
        pauseResumeButton = null
        isExpanded = false
        if (view != null) {
            runCatching {
                if (view.isAttachedToWindow) {
                    windowManager?.removeViewImmediate(view)
                }
            }
        }
    }

    override fun onDestroy() {
        removeOverlay()
        super.onDestroy()
    }

    /**
     * Crisp custom-drawn Study Buddy mascot matching the glossy visor & reactive eye palette.
     */
    private class BuddyMascotOverlayView(
        context: Context,
        skinId: String
    ) : View(context) {

        private val bodyTop: Int
        private val bodyBottom: Int
        private val visorColor: Int
        private val eyeColor: Int
        private val auraColor: Int

        init {
            when (skinId) {
                "aurora_cyan" -> {
                    bodyTop = Color.parseColor("#E0F2FE")
                    bodyBottom = Color.parseColor("#BAE6FD")
                    visorColor = Color.parseColor("#082F49")
                    eyeColor = Color.parseColor("#38BDF8")
                    auraColor = Color.parseColor("#550EA5E9")
                }
                "solar_gold" -> {
                    bodyTop = Color.parseColor("#FEF3C7")
                    bodyBottom = Color.parseColor("#FDE68A")
                    visorColor = Color.parseColor("#292524")
                    eyeColor = Color.parseColor("#FBBF24")
                    auraColor = Color.parseColor("#55FBBF24")
                }
                "obsidian_neon" -> {
                    bodyTop = Color.parseColor("#1E293B")
                    bodyBottom = Color.parseColor("#090D16")
                    visorColor = Color.parseColor("#020617")
                    eyeColor = Color.parseColor("#22D3EE")
                    auraColor = Color.parseColor("#668B5CF6")
                }
                else -> {
                    bodyTop = Color.WHITE
                    bodyBottom = Color.parseColor("#FFE4E6")
                    visorColor = Color.parseColor("#0F172A")
                    eyeColor = Color.parseColor("#FB7185")
                    auraColor = Color.parseColor("#55E11D48")
                }
            }
        }

        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val rect = RectF()

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val w = width.toFloat()
            val h = height.toFloat()
            val cx = w / 2f
            val cy = h / 2f + h * 0.04f

            // Subtle outer glow aura
            paint.style = Paint.Style.FILL
            paint.color = auraColor
            canvas.drawCircle(cx, cy, w * 0.46f, paint)

            // Antenna stem & glowing orb
            paint.strokeWidth = w * 0.05f
            paint.color = bodyBottom
            canvas.drawLine(cx, cy - h * 0.30f, cx, h * 0.12f, paint)
            paint.color = eyeColor
            canvas.drawCircle(cx, h * 0.10f, w * 0.075f, paint)

            // Glossy rounded head shell
            rect.set(w * 0.12f, h * 0.20f, w * 0.88f, h * 0.82f)
            paint.color = bodyTop
            canvas.drawRoundRect(rect, w * 0.26f, w * 0.26f, paint)
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = w * 0.03f
            paint.color = bodyBottom
            canvas.drawRoundRect(rect, w * 0.26f, w * 0.26f, paint)

            // Dark curved visor screen
            paint.style = Paint.Style.FILL
            rect.set(w * 0.20f, h * 0.30f, w * 0.80f, h * 0.70f)
            paint.color = visorColor
            canvas.drawRoundRect(rect, w * 0.16f, w * 0.16f, paint)

            // Focused glowing eyes
            paint.color = eyeColor
            rect.set(w * 0.29f, h * 0.43f, w * 0.43f, h * 0.56f)
            canvas.drawRoundRect(rect, w * 0.06f, w * 0.06f, paint)
            rect.set(w * 0.57f, h * 0.43f, w * 0.71f, h * 0.56f)
            canvas.drawRoundRect(rect, w * 0.06f, w * 0.06f, paint)
        }
    }

    companion object {
        const val ACTION_START = "com.mayank.studyflow.ACTION_FLOATING_BUDDY_START"
        const val ACTION_UPDATE = "com.mayank.studyflow.ACTION_FLOATING_BUDDY_UPDATE"
        const val ACTION_STOP = "com.mayank.studyflow.ACTION_FLOATING_BUDDY_STOP"
        const val ACTION_TOGGLE_PAUSE = "com.mayank.studyflow.ACTION_FLOATING_BUDDY_TOGGLE_PAUSE"

        const val EXTRA_IS_RUNNING = "extra_fb_running"
        const val EXTRA_KEEP_WHEN_PAUSED = "extra_fb_keep_when_paused"
        const val EXTRA_IS_COUNT_UP = "extra_fb_count_up"
        const val EXTRA_STRICT_MODE = "extra_fb_strict"
        const val EXTRA_TOTAL_SECONDS = "extra_fb_total_seconds"
        const val EXTRA_REMAINING_SECONDS = "extra_fb_remaining_seconds"
        const val EXTRA_ELAPSED_SECONDS = "extra_fb_elapsed_seconds"
        const val EXTRA_END_EPOCH_MS = "extra_fb_end_epoch_ms"
        const val EXTRA_START_EPOCH_MS = "extra_fb_start_epoch_ms"
        const val EXTRA_SKIN_ID = "extra_fb_skin_id"
        const val EXTRA_IS_DARK = "extra_fb_is_dark"

        fun startOrUpdate(
            context: Context,
            isRunning: Boolean,
            isCountUp: Boolean,
            strictModeEnabled: Boolean,
            totalSeconds: Int,
            remainingSeconds: Int,
            elapsedSeconds: Int,
            endEpochMs: Long,
            startEpochMs: Long,
            skinId: String,
            isDark: Boolean,
            keepWhenPaused: Boolean = false
        ) {
            if (!PermissionsHelper.hasOverlay(context)) return
            val intent = Intent(context, FloatingBuddyService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_IS_RUNNING, isRunning)
                putExtra(EXTRA_KEEP_WHEN_PAUSED, keepWhenPaused)
                putExtra(EXTRA_IS_COUNT_UP, isCountUp)
                putExtra(EXTRA_STRICT_MODE, strictModeEnabled)
                putExtra(EXTRA_TOTAL_SECONDS, totalSeconds)
                putExtra(EXTRA_REMAINING_SECONDS, remainingSeconds)
                putExtra(EXTRA_ELAPSED_SECONDS, elapsedSeconds)
                putExtra(EXTRA_END_EPOCH_MS, endEpochMs)
                putExtra(EXTRA_START_EPOCH_MS, startEpochMs)
                putExtra(EXTRA_SKIN_ID, skinId)
                putExtra(EXTRA_IS_DARK, isDark)
            }
            runCatching { context.startService(intent) }
        }

        fun stop(context: Context) {
            runCatching {
                context.stopService(Intent(context, FloatingBuddyService::class.java))
            }
        }
    }
}
