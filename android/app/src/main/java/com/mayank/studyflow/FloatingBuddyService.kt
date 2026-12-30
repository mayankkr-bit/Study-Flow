package com.mayank.studyflow

import android.animation.ValueAnimator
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
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.animation.DecelerateInterpolator
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.abs

/**
 * Lightweight draggable edge-docked Floating Study Buddy hover timer overlay.
 * - Requires optional SYSTEM_ALERT_WINDOW permission (safely no-ops if revoked/denied).
 * - Displays the glossy Study Buddy mascot with a live countdown/count-up pill.
 * - Clicking Pause freezes the timer cleanly WITHOUT dismissing the Study Buddy.
 * - Dragging downward reveals a circular bottom `×` dismiss zone to remove it from the screen.
 * - Releasing a drag smoothly edge-snaps the bubble with a GPU-friendly ValueAnimator.
 * - Tapping expands a compact Liquid Glass card with Studied/Remaining, Pause/Resume
 *   (hidden in Strict Mode), built-in active To-Do checklist, Quick Add task input,
 *   and Back to StudyFlow. Tapping outside or pressing Close collapses back to the bubble.
 */
class FloatingBuddyService : Service() {

    private var windowManager: WindowManager? = null
    private var rootView: OutsideTouchLinearLayout? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private var expandedCard: LinearLayout? = null
    private var pillTimeText: TextView? = null
    private var pillBgDrawable: GradientDrawable? = null
    private var cardStudiedText: TextView? = null
    private var cardRemainingText: TextView? = null
    private var pauseResumeButton: TextView? = null
    private var tasksHeaderCountText: TextView? = null
    private var tasksContainer: LinearLayout? = null
    private var tasksScrollView: MaxHeightScrollView? = null
    private var quickAddInput: EditText? = null
    private var edgeSnapAnimator: ValueAnimator? = null
    private var isInputFocused = false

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

    private class OutsideTouchLinearLayout(context: Context) : LinearLayout(context) {
        var onOutsideTouch: (() -> Unit)? = null

        override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
            if (ev.actionMasked == MotionEvent.ACTION_OUTSIDE) {
                onOutsideTouch?.invoke()
                return false
            }
            return super.dispatchTouchEvent(ev)
        }
    }

    private class MaxHeightScrollView(context: Context, private val maxHeightPx: Int) : ScrollView(context) {
        override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
            val cappedSpec = MeasureSpec.makeMeasureSpec(maxHeightPx, MeasureSpec.AT_MOST)
            super.onMeasure(widthMeasureSpec, cappedSpec)
        }
    }

    private data class OverlayTaskItem(
        val id: String,
        val title: String,
        val completed: Boolean,
        val priority: String,
        val durationMinutes: Int
    )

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
                    if (isExpanded) {
                        refreshTasksFromPrefs()
                    }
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

    private fun collapsedFlags(): Int =
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN

    private fun expandedFlags(focusableForInput: Boolean): Int {
        val base = WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
        return if (focusableForInput) {
            base
        } else {
            base or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
        }
    }

    private fun setInputFocusable(focusable: Boolean) {
        val container = rootView ?: return
        val p = layoutParams ?: return
        val wm = windowManager ?: return
        if (isInputFocused == focusable) return
        isInputFocused = focusable
        if (!isExpanded) return
        p.flags = expandedFlags(focusableForInput = focusable)
        p.softInputMode = if (focusable) {
            WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE or
                WindowManager.LayoutParams.SOFT_INPUT_ADJUST_PAN
        } else {
            WindowManager.LayoutParams.SOFT_INPUT_STATE_HIDDEN
        }
        runCatching {
            if (container.isAttachedToWindow) {
                wm.updateViewLayout(container, p)
            }
        }
    }

    private fun hideKeyboard(target: View?) {
        val v = target ?: quickAddInput ?: return
        runCatching {
            val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
            imm?.hideSoftInputFromWindow(v.windowToken, 0)
        }
    }

    private fun showKeyboard(target: EditText) {
        target.postDelayed({
            runCatching {
                target.requestFocus()
                val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                imm?.showSoftInput(target, InputMethodManager.SHOW_IMPLICIT)
            }
        }, 60L)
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
                collapsedFlags(),
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.START
                x = (screenWidth - dp(86)).coerceAtLeast(0)
                y = (screenHeight * 0.34f).toInt().coerceAtLeast(dp(80))
            }
            layoutParams = params

            val container = OutsideTouchLinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                alpha = 0.92f
                onOutsideTouch = {
                    if (isExpanded) {
                        collapseCard()
                    }
                }
            }

            // Expanded compact Liquid Glass mini-card + To-Do checklist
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

            // Drag freely, smooth edge-snap on release, bottom "×" dismiss target while dragging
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
                        edgeSnapAnimator?.cancel()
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
                                val targetX = if (dockedRight) {
                                    (screenWidth - dp(74)).coerceAtLeast(0)
                                } else {
                                    dp(4)
                                }
                                animateEdgeSnap(container, p, targetX)
                            }
                        }
                        container.alpha = if (isExpanded) 1f else 0.92f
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

    private fun animateEdgeSnap(
        container: View,
        params: WindowManager.LayoutParams,
        targetX: Int
    ) {
        edgeSnapAnimator?.cancel()
        val wm = windowManager ?: return
        val startX = params.x
        if (startX == targetX) return
        edgeSnapAnimator = ValueAnimator.ofInt(startX, targetX).apply {
            duration = 180L
            interpolator = DecelerateInterpolator()
            addUpdateListener { anim ->
                params.x = anim.animatedValue as Int
                runCatching {
                    if (container.isAttachedToWindow) {
                        wm.updateViewLayout(container, params)
                    }
                }
            }
            start()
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

    @SuppressLint("ClickableViewAccessibility")
    private fun buildMiniCard(): LinearLayout {
        val bgColor = if (isDark) Color.parseColor("#EC0F172A") else Color.parseColor("#F5FFFFFF")
        val strokeColor = if (isDark) Color.parseColor("#47FFFFFF") else Color.parseColor("#FFE4E6")
        val primaryText = if (isDark) Color.WHITE else Color.parseColor("#0F172A")
        val secondaryText = if (isDark) Color.parseColor("#CBD5E1") else Color.parseColor("#475569")
        val subtleDivider = if (isDark) Color.parseColor("#24FFFFFF") else Color.parseColor("#180F172A")
        val inputBgColor = if (isDark) Color.parseColor("#1EFFFFFF") else Color.parseColor("#F1F5F9")

        val cardBg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(22).toFloat()
            setColor(bgColor)
            setStroke(dp(1), strokeColor)
        }

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = cardBg
            setPadding(dp(14), dp(12), dp(14), dp(12))
            elevation = dp(14).toFloat()
            layoutParams = LinearLayout.LayoutParams(dp(258), LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                marginEnd = dp(8)
                marginStart = dp(4)
            }
        }

        // Top header row: Title + Collapse button (drag bubble to bottom × to remove service)
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val titleView = TextView(this).apply {
            text = "Study Buddy"
            setTextColor(primaryText)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val closeBtn = ImageView(this).apply {
            setImageResource(android.R.drawable.ic_menu_close_clear_cancel)
            setColorFilter(secondaryText)
            contentDescription = "Collapse"
            setPadding(dp(4), dp(4), dp(4), dp(4))
            layoutParams = LinearLayout.LayoutParams(dp(26), dp(26))
            setOnClickListener {
                collapseCard()
            }
        }
        header.addView(titleView)
        header.addView(closeBtn)
        card.addView(header)

        // Compact timer metrics + Pause/Resume row
        val timerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(6), 0, dp(10))
        }
        val metricsCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val studiedTv = TextView(this).apply {
            setTextColor(secondaryText)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
        }
        val remainingTv = TextView(this).apply {
            setTextColor(primaryText)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f)
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            setPadding(0, dp(1), 0, 0)
        }
        cardStudiedText = studiedTv
        cardRemainingText = remainingTv
        metricsCol.addView(studiedTv)
        metricsCol.addView(remainingTv)
        timerRow.addView(metricsCol)

        // Pause / Resume button (AUTOMATICALLY HIDDEN in Strict Mode; NEVER hides Study Buddy)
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
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            setPadding(dp(12), dp(6), dp(12), dp(6))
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
        timerRow.addView(pauseBtn)
        card.addView(timerRow)

        // Hairline divider
        card.addView(
            View(this).apply {
                setBackgroundColor(subtleDivider)
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(1))
            }
        )

        // Built-in To-Do header
        val tasksHeader = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(8), 0, dp(4))
        }
        val tasksLabel = TextView(this).apply {
            text = "ACTIVE TASKS"
            setTextColor(secondaryText)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 9.5f)
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            letterSpacing = 0.08f
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val tasksCountTv = TextView(this).apply {
            text = "0 left"
            setTextColor(secondaryText)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        }
        tasksHeaderCountText = tasksCountTv
        tasksHeader.addView(tasksLabel)
        tasksHeader.addView(tasksCountTv)
        card.addView(tasksHeader)

        // Scrollable checklist capped cleanly so card never dominates the screen
        val listLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        tasksContainer = listLayout
        val scroll = MaxHeightScrollView(this, dp(148)).apply {
            isVerticalScrollBarEnabled = false
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            addView(
                listLayout,
                FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT
                )
            )
        }
        tasksScrollView = scroll
        card.addView(scroll)

        // Quick Add Task row (temporarily enables window focus for soft keyboard)
        val addRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(8), 0, dp(10))
        }
        val inputBg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(12).toFloat()
            setColor(inputBgColor)
            setStroke(dp(1), subtleDivider)
        }
        val addInput = EditText(this).apply {
            hint = "Quick add task…"
            setHintTextColor(if (isDark) Color.parseColor("#88CBD5E1") else Color.parseColor("#94A3B8"))
            setTextColor(primaryText)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            background = inputBg
            isSingleLine = true
            maxLines = 1
            imeOptions = EditorInfo.IME_ACTION_DONE
            setPadding(dp(10), dp(7), dp(10), dp(7))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = dp(6)
            }
            setOnTouchListener { v, event ->
                if (event.actionMasked == MotionEvent.ACTION_UP) {
                    setInputFocusable(true)
                    showKeyboard(v as EditText)
                }
                false
            }
            setOnEditorActionListener { _, actionId, _ ->
                if (actionId == EditorInfo.IME_ACTION_DONE) {
                    submitQuickAddTask()
                    true
                } else {
                    false
                }
            }
        }
        quickAddInput = addInput
        addRow.addView(addInput)

        val addBtnBg = GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,
            intArrayOf(Color.parseColor("#E11D48"), Color.parseColor("#F43F5E"))
        ).apply {
            shape = GradientDrawable.OVAL
        }
        val addBtn = TextView(this).apply {
            text = "+"
            background = addBtnBg
            gravity = Gravity.CENTER
            includeFontPadding = false
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(dp(32), dp(32))
            setOnClickListener {
                submitQuickAddTask()
            }
        }
        addRow.addView(addBtn)
        card.addView(addRow)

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

    private fun refreshTasksFromPrefs() {
        val listLayout = tasksContainer ?: return
        listLayout.removeAllViews()
        val tasks = readTasksFromPrefs()
        val activeCount = tasks.count { !it.completed }
        tasksHeaderCountText?.text = if (activeCount == 1) "1 left" else "$activeCount left"

        val primaryText = if (isDark) Color.WHITE else Color.parseColor("#0F172A")
        val secondaryText = if (isDark) Color.parseColor("#94A3B8") else Color.parseColor("#64748B")
        val rowBgColor = if (isDark) Color.parseColor("#14FFFFFF") else Color.parseColor("#080F172A")

        if (tasks.isEmpty()) {
            val emptyTv = TextView(this).apply {
                text = "No tasks yet. Add one below!"
                setTextColor(secondaryText)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
                setPadding(dp(6), dp(10), dp(6), dp(10))
                gravity = Gravity.CENTER
            }
            listLayout.addView(emptyTv)
            return
        }

        // Show unchecked tasks first, then recently completed (up to 10 total for snappy height)
        val sorted = tasks.sortedWith(compareBy<OverlayTaskItem> { it.completed }).take(10)
        sorted.forEach { task ->
            val rowBg = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(10).toFloat()
                setColor(rowBgColor)
            }
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = rowBg
                setPadding(dp(8), dp(7), dp(8), dp(7))
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    bottomMargin = dp(4)
                }
                setOnClickListener {
                    toggleTaskInPrefs(task.id)
                }
            }

            // Circular checkbox with crisp Canvas vector checkmark (zero Unicode symbols)
            val checkSize = dp(17)
            val checkBg = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                if (task.completed) {
                    setColor(Color.parseColor("#10B981"))
                    setStroke(dp(1), Color.parseColor("#10B981"))
                } else {
                    setColor(Color.TRANSPARENT)
                    setStroke(dp(2), if (isDark) Color.parseColor("#80CBD5E1") else Color.parseColor("#94A3B8"))
                }
            }
            val checkBoxFrame = FrameLayout(this).apply {
                background = checkBg
                layoutParams = LinearLayout.LayoutParams(checkSize, checkSize).apply {
                    marginEnd = dp(8)
                }
            }
            if (task.completed) {
                checkBoxFrame.addView(
                    CheckMarkOverlayView(this),
                    FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        FrameLayout.LayoutParams.MATCH_PARENT
                    )
                )
            }
            row.addView(checkBoxFrame)

            // Priority dot
            val dotColor = when (task.priority.lowercase(Locale.US)) {
                "high" -> Color.parseColor("#EF4444")
                "low" -> Color.parseColor("#38BDF8")
                "none" -> Color.parseColor("#94A3B8")
                else -> Color.parseColor("#F59E0B")
            }
            val dotBg = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(dotColor)
            }
            row.addView(
                View(this).apply {
                    background = dotBg
                    alpha = if (task.completed) 0.45f else 1f
                    layoutParams = LinearLayout.LayoutParams(dp(6), dp(6)).apply {
                        marginEnd = dp(6)
                    }
                }
            )

            // Title
            val titleTv = TextView(this).apply {
                text = task.title
                setTextColor(if (task.completed) secondaryText else primaryText)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
                typeface = Typeface.create("sans-serif", if (task.completed) Typeface.NORMAL else Typeface.BOLD)
                maxLines = 2
                ellipsize = TextUtils.TruncateAt.END
                if (task.completed) {
                    paintFlags = paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
                }
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            row.addView(titleTv)

            listLayout.addView(row)
        }
    }

    private fun readTasksFromPrefs(): List<OverlayTaskItem> {
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = runCatching { prefs.getString(KEY_STATE_JSON, null) }.getOrNull() ?: return emptyList()
        return runCatching {
            val root = JSONObject(raw)
            val arr = root.optJSONArray("tasks") ?: return emptyList()
            val out = ArrayList<OverlayTaskItem>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id").trim()
                val title = obj.optString("title").trim()
                if (id.isEmpty() || title.isEmpty()) continue
                out.add(
                    OverlayTaskItem(
                        id = id,
                        title = title,
                        completed = obj.optBoolean("completed", false),
                        priority = obj.optString("priority", "medium"),
                        durationMinutes = obj.optInt("durationMinutes", 25).coerceAtLeast(1)
                    )
                )
            }
            out
        }.getOrDefault(emptyList())
    }

    private fun toggleTaskInPrefs(taskId: String) {
        runCatching {
            val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val raw = prefs.getString(KEY_STATE_JSON, null) ?: return
            val root = JSONObject(raw)
            val arr = root.optJSONArray("tasks") ?: return
            var changed = false
            var newCompleted = false
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                if (obj.optString("id") == taskId) {
                    newCompleted = !obj.optBoolean("completed", false)
                    obj.put("completed", newCompleted)
                    changed = true
                    break
                }
            }
            if (changed) {
                // Keep pinned Anchor Task completion state synced when the same task is pinned
                val pers = root.optJSONObject("personalization")
                if (pers != null && pers.optString("anchorTaskId") == taskId) {
                    pers.put("anchorTaskCompleted", newCompleted)
                }
                prefs.edit().putString(KEY_STATE_JSON, root.toString()).commit()
                refreshTasksFromPrefs()
                broadcastTasksUpdated()
            }
        }
    }

    private fun submitQuickAddTask() {
        val input = quickAddInput ?: return
        val title = input.text?.toString()?.trim().orEmpty()
        if (title.isEmpty()) {
            hideKeyboard(input)
            setInputFocusable(false)
            return
        }
        runCatching {
            val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val raw = prefs.getString(KEY_STATE_JSON, null)
            val root = if (!raw.isNullOrBlank()) JSONObject(raw) else JSONObject()
            val arr = root.optJSONArray("tasks") ?: JSONArray().also { root.put("tasks", it) }
            val todayKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            val newTask = JSONObject().apply {
                put("id", "task_${UUID.randomUUID().toString().take(8)}")
                put("title", title.take(80))
                put("subjectId", JSONObject.NULL)
                put("durationMinutes", 25)
                put("completed", false)
                put("priority", "medium")
                put("dueDateKey", todayKey)
                put("xpAwarded", false)
            }
            // Prepend so the newly added task immediately appears at top of the compact drawer
            val updatedArr = JSONArray()
            updatedArr.put(newTask)
            for (i in 0 until arr.length()) {
                updatedArr.put(arr.get(i))
            }
            root.put("tasks", updatedArr)
            prefs.edit().putString(KEY_STATE_JSON, root.toString()).commit()
            input.setText("")
            hideKeyboard(input)
            setInputFocusable(false)
            refreshTasksFromPrefs()
            broadcastTasksUpdated()
        }
    }

    private fun broadcastTasksUpdated() {
        runCatching {
            sendBroadcast(
                Intent(ACTION_TASKS_UPDATED).apply {
                    setPackage(packageName)
                }
            )
        }
    }

    private fun toggleExpanded() {
        if (isExpanded) {
            collapseCard()
        } else {
            expandCard()
        }
    }

    private fun expandCard() {
        val card = expandedCard ?: return
        val container = rootView ?: return
        val p = layoutParams ?: return
        val wm = windowManager ?: return
        edgeSnapAnimator?.cancel()
        isExpanded = true
        isInputFocused = false
        card.visibility = View.VISIBLE
        container.alpha = 1f
        val dm = resources.displayMetrics
        p.x = (dm.widthPixels - dp(340)).coerceAtLeast(dp(8))
        p.flags = expandedFlags(focusableForInput = false)
        p.softInputMode = WindowManager.LayoutParams.SOFT_INPUT_STATE_HIDDEN
        refreshPauseButton()
        updateTimeLabels()
        refreshTasksFromPrefs()
        runCatching {
            if (container.isAttachedToWindow) {
                wm.updateViewLayout(container, p)
            }
        }
    }

    private fun collapseCard() {
        val card = expandedCard ?: return
        val container = rootView ?: return
        val p = layoutParams ?: return
        val wm = windowManager ?: return
        if (!isExpanded) return
        hideKeyboard(quickAddInput)
        isExpanded = false
        isInputFocused = false
        card.visibility = View.GONE
        container.alpha = 0.92f
        val dm = resources.displayMetrics
        p.x = if (dockedRight) (dm.widthPixels - dp(74)).coerceAtLeast(0) else dp(4)
        p.flags = collapsedFlags()
        p.softInputMode = WindowManager.LayoutParams.SOFT_INPUT_STATE_HIDDEN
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
            else -> "Left · $formatted"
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
        edgeSnapAnimator?.cancel()
        edgeSnapAnimator = null
        hideKeyboard(quickAddInput)
        hideDismissZone()
        val view = rootView
        rootView = null
        expandedCard = null
        pillTimeText = null
        pillBgDrawable = null
        cardStudiedText = null
        cardRemainingText = null
        pauseResumeButton = null
        tasksHeaderCountText = null
        tasksContainer = null
        tasksScrollView = null
        quickAddInput = null
        isExpanded = false
        isInputFocused = false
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

    /** Crisp vector-drawn white checkmark inside circular task checkbox (zero Unicode symbols). */
    private class CheckMarkOverlayView(context: Context) : View(context) {
        private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val w = width.toFloat()
            val h = height.toFloat()
            strokePaint.strokeWidth = (w * 0.14f).coerceAtLeast(2f)
            canvas.drawLine(w * 0.26f, h * 0.52f, w * 0.44f, h * 0.70f, strokePaint)
            canvas.drawLine(w * 0.44f, h * 0.70f, w * 0.75f, h * 0.34f, strokePaint)
        }
    }

    companion object {
        private const val PREFS_NAME = "studyflow_prefs"
        private const val KEY_STATE_JSON = "studyflow_step6_v1"

        const val ACTION_START = "com.mayank.studyflow.ACTION_FLOATING_BUDDY_START"
        const val ACTION_UPDATE = "com.mayank.studyflow.ACTION_FLOATING_BUDDY_UPDATE"
        const val ACTION_STOP = "com.mayank.studyflow.ACTION_FLOATING_BUDDY_STOP"
        const val ACTION_TOGGLE_PAUSE = "com.mayank.studyflow.ACTION_FLOATING_BUDDY_TOGGLE_PAUSE"
        const val ACTION_TASKS_UPDATED = "com.mayank.studyflow.ACTION_FLOATING_BUDDY_TASKS_UPDATED"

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
