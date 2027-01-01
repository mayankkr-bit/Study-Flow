package com.mayank.studyflow.widgets

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.SweepGradient
import android.os.Build
import android.widget.RemoteViews
import com.mayank.studyflow.MainActivity
import com.mayank.studyflow.R
import com.mayank.studyflow.data.StudyFlowStateStore
import org.json.JSONObject
import java.util.Calendar
import java.util.Locale

/**
 * Lightweight, zero-polling Home Screen Widget updater for StudyFlow.
 * Reads compact snapshot keys written by StudyFlowStateStore (with JSON fallback)
 * and updates both the 4×2 Progress widget and the 2×2 Quick Focus widget only when:
 *   - a focus session finishes
 *   - the daily target changes
 *   - the date rolls over at local midnight
 *   - the user places or refreshes a widget
 */
object StudyFlowWidgetUpdater {

    const val KEY_WIDGET_DATE_KEY = "sf_widget_date_key"
    const val KEY_WIDGET_TODAY_MINUTES = "sf_widget_today_minutes"
    const val KEY_WIDGET_DAILY_GOAL_MINUTES = "sf_widget_daily_goal_minutes"
    const val KEY_WIDGET_STREAK_DAYS = "sf_widget_streak_days"

    const val ACTION_WIDGET_MIDNIGHT_REFRESH = "com.mayank.studyflow.ACTION_WIDGET_MIDNIGHT_REFRESH"
    private const val MIDNIGHT_REQUEST_CODE = 77021

    data class WidgetSnapshot(
        val todayMinutes: Int,
        val dailyGoalMinutes: Int,
        val streakDays: Int,
        val progressPercent: Int
    )

    fun saveSnapshot(
        context: Context,
        dateKey: String,
        todayMinutes: Int,
        dailyGoalMinutes: Int,
        streakDays: Int
    ) {
        try {
            val sp = context.applicationContext.getSharedPreferences(
                StudyFlowStateStore.PREFS_NAME,
                Context.MODE_PRIVATE
            )
            sp.edit()
                .putString(KEY_WIDGET_DATE_KEY, dateKey)
                .putInt(KEY_WIDGET_TODAY_MINUTES, todayMinutes.coerceAtLeast(0))
                .putInt(KEY_WIDGET_DAILY_GOAL_MINUTES, dailyGoalMinutes.coerceIn(30, 1200))
                .putInt(KEY_WIDGET_STREAK_DAYS, streakDays.coerceAtLeast(0))
                .apply()
        } catch (_: Throwable) {
        }
    }

    private fun currentDateKey(): String {
        val cal = Calendar.getInstance()
        return String.format(
            Locale.US,
            "%04d-%02d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun readSnapshot(context: Context): WidgetSnapshot {
        val todayKey = currentDateKey()
        val sp = context.applicationContext.getSharedPreferences(
            StudyFlowStateStore.PREFS_NAME,
            Context.MODE_PRIVATE
        )
        var todayMinutes = 0
        var goalMinutes = 240
        var streakDays = 0

        val savedDate = sp.getString(KEY_WIDGET_DATE_KEY, null)
        if (!savedDate.isNullOrBlank()) {
            todayMinutes = if (savedDate == todayKey) {
                sp.getInt(KEY_WIDGET_TODAY_MINUTES, 0).coerceAtLeast(0)
            } else {
                0
            }
            goalMinutes = sp.getInt(KEY_WIDGET_DAILY_GOAL_MINUTES, 240).coerceIn(30, 1200)
            streakDays = sp.getInt(KEY_WIDGET_STREAK_DAYS, 0).coerceAtLeast(0)
        } else {
            // Fallback: read from main state JSON once before snapshot keys exist
            val raw = sp.getString("state_json", null)
            if (!raw.isNullOrBlank()) {
                try {
                    val root = JSONObject(raw)
                    goalMinutes = root.optInt("dailyGoalMinutes", 240).coerceIn(30, 1200)
                    streakDays = root.optInt("streakDays", 0).coerceAtLeast(0)
                    val history = root.optJSONArray("sessionHistory")
                    if (history != null) {
                        var sum = 0
                        for (i in 0 until history.length()) {
                            val obj = history.optJSONObject(i) ?: continue
                            if (obj.optString("dayKey") == todayKey) {
                                sum += obj.optInt("durationMinutes", 0).coerceAtLeast(0)
                            }
                        }
                        todayMinutes = sum
                    }
                } catch (_: Throwable) {
                }
            }
        }

        val pct = ((todayMinutes * 100f) / goalMinutes.toFloat()).toInt().coerceIn(0, 100)
        return WidgetSnapshot(
            todayMinutes = todayMinutes,
            dailyGoalMinutes = goalMinutes,
            streakDays = streakDays,
            progressPercent = pct
        )
    }

    fun formatCompact(totalMin: Int): String {
        val safe = totalMin.coerceAtLeast(0)
        val h = safe / 60
        val m = safe % 60
        return when {
            h > 0 && m > 0 -> "${h}h ${m}m"
            h > 0 -> "${h}h"
            else -> "${m}m"
        }
    }

    fun updateAllWidgets(context: Context) {
        val appCtx = context.applicationContext
        val manager = AppWidgetManager.getInstance(appCtx) ?: return
        val snapshot = readSnapshot(appCtx)

        val progressIds = manager.getAppWidgetIds(
            ComponentName(appCtx, StudyFlowProgressWidgetProvider::class.java)
        )
        progressIds.forEach { id ->
            manager.updateAppWidget(id, buildProgressRemoteViews(appCtx, snapshot))
        }

        val quickIds = manager.getAppWidgetIds(
            ComponentName(appCtx, StudyFlowQuickFocusWidgetProvider::class.java)
        )
        quickIds.forEach { id ->
            manager.updateAppWidget(id, buildQuickFocusRemoteViews(appCtx, snapshot))
        }

        if (progressIds.isNotEmpty() || quickIds.isNotEmpty()) {
            scheduleNextMidnightRefresh(appCtx)
        }
    }

    internal fun buildProgressRemoteViews(context: Context, snapshot: WidgetSnapshot): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_progress_4x2)
        val timeText = "${formatCompact(snapshot.todayMinutes)} / ${formatCompact(snapshot.dailyGoalMinutes)}"
        views.setTextViewText(R.id.widget_progress_time, timeText)
        views.setTextViewText(R.id.widget_progress_pct, "${snapshot.progressPercent}% of daily target")
        views.setTextViewText(R.id.widget_progress_streak, "${snapshot.streakDays}d streak")
        views.setProgressBar(R.id.widget_progress_bar, 100, snapshot.progressPercent, false)

        val openAppIntent = buildOpenAppPendingIntent(context, requestCode = 77001)
        views.setOnClickPendingIntent(R.id.widget_progress_root, openAppIntent)

        val quickStartIntent = buildQuickStartPendingIntent(context, requestCode = 77002)
        views.setOnClickPendingIntent(R.id.widget_progress_start_btn, quickStartIntent)
        return views
    }

    internal fun buildQuickFocusRemoteViews(context: Context, snapshot: WidgetSnapshot): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_quick_focus_2x2)
        views.setTextViewText(R.id.widget_quick_pct, "${snapshot.progressPercent}%")
        views.setTextViewText(R.id.widget_quick_time, formatCompact(snapshot.todayMinutes))
        val ringBitmap = renderCircularRingBitmap(
            progressFraction = (snapshot.progressPercent / 100f).coerceIn(0f, 1f),
            sizePx = 220
        )
        views.setImageViewBitmap(R.id.widget_quick_ring, ringBitmap)

        val openAppIntent = buildOpenAppPendingIntent(context, requestCode = 77011)
        views.setOnClickPendingIntent(R.id.widget_quick_root, openAppIntent)

        val quickStartIntent = buildQuickStartPendingIntent(context, requestCode = 77012)
        views.setOnClickPendingIntent(R.id.widget_quick_focus_btn, quickStartIntent)
        return views
    }

    private fun buildOpenAppPendingIntent(context: Context, requestCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        return PendingIntent.getActivity(context, requestCode, intent, flags)
    }

    private fun buildQuickStartPendingIntent(context: Context, requestCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            action = MainActivity.ACTION_SHORTCUT_START_25M
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        return PendingIntent.getActivity(context, requestCode, intent, flags)
    }

    private fun renderCircularRingBitmap(progressFraction: Float, sizePx: Int): Bitmap {
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val stroke = sizePx * 0.105f
        val pad = stroke * 0.65f
        val oval = RectF(pad, pad, sizePx - pad, sizePx - pad)

        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = stroke
            color = Color.argb(46, 255, 255, 255)
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawArc(oval, 0f, 360f, false, trackPaint)

        val sweep = (progressFraction * 360f).coerceIn(0f, 360f)
        if (sweep > 0.5f) {
            val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = stroke
                strokeCap = Paint.Cap.ROUND
                shader = SweepGradient(
                    sizePx / 2f,
                    sizePx / 2f,
                    intArrayOf(
                        Color.parseColor("#8B5CF6"),
                        Color.parseColor("#C4B5FD"),
                        Color.parseColor("#FBBF24"),
                        Color.parseColor("#8B5CF6")
                    ),
                    null
                )
            }
            canvas.save()
            canvas.rotate(-90f, sizePx / 2f, sizePx / 2f)
            canvas.drawArc(oval, 0f, sweep, false, arcPaint)
            canvas.restore()
        }
        return bmp
    }

    /**
     * Schedules a single battery-friendly local midnight wakeup (00:00:05) so widget counts
     * roll over to 0m automatically without continuous polling.
     */
    fun scheduleNextMidnightRefresh(context: Context) {
        try {
            val appCtx = context.applicationContext
            val alarmManager = appCtx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val intent = Intent(appCtx, StudyFlowWidgetMidnightReceiver::class.java).apply {
                action = ACTION_WIDGET_MIDNIGHT_REFRESH
            }
            val pending = PendingIntent.getBroadcast(
                appCtx,
                MIDNIGHT_REQUEST_CODE,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val nextMidnight = Calendar.getInstance().apply {
                add(Calendar.DAY_OF_YEAR, 1)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 5)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC, nextMidnight, pending)
            } else {
                alarmManager.set(AlarmManager.RTC, nextMidnight, pending)
            }
        } catch (_: Throwable) {
        }
    }
}

/** 4×2 Home Screen Progress Widget matching StudyFlow's dark glass aesthetic. */
class StudyFlowProgressWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val snapshot = StudyFlowWidgetUpdater.readSnapshot(context)
        appWidgetIds.forEach { id ->
            appWidgetManager.updateAppWidget(
                id,
                StudyFlowWidgetUpdater.buildProgressRemoteViews(context, snapshot)
            )
        }
        StudyFlowWidgetUpdater.scheduleNextMidnightRefresh(context)
    }

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        StudyFlowWidgetUpdater.scheduleNextMidnightRefresh(context)
    }
}

/** 2×2 Compact Circular Progress Ring & One-Tap Focus Widget. */
class StudyFlowQuickFocusWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val snapshot = StudyFlowWidgetUpdater.readSnapshot(context)
        appWidgetIds.forEach { id ->
            appWidgetManager.updateAppWidget(
                id,
                StudyFlowWidgetUpdater.buildQuickFocusRemoteViews(context, snapshot)
            )
        }
        StudyFlowWidgetUpdater.scheduleNextMidnightRefresh(context)
    }

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        StudyFlowWidgetUpdater.scheduleNextMidnightRefresh(context)
    }
}

/** Handles midnight rollover, date change, and timezone/clock shifts cleanly with zero polling. */
class StudyFlowWidgetMidnightReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        StudyFlowWidgetUpdater.updateAllWidgets(context)
    }
}
