package com.mayank.studyflow

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat

/**
 * Lightweight foreground service keeping active Focus/Break timers alive
 * with a calm ongoing status-bar / lock-screen countdown notification.
 */
class FocusTimerService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopForegroundCompat()
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_START, ACTION_UPDATE -> {
                val title = intent.getStringExtra(EXTRA_TITLE).orEmpty().ifBlank { "Focus Sprint" }
                val content = intent.getStringExtra(EXTRA_CONTENT).orEmpty().ifBlank { "Open StudyFlow" }
                val endEpochMs = intent.getLongExtra(EXTRA_END_EPOCH_MS, 0L)
                val startEpochMs = intent.getLongExtra(EXTRA_START_EPOCH_MS, 0L)
                val isCountUp = intent.getBooleanExtra(EXTRA_IS_COUNT_UP, false)
                val notification = buildNotification(title, content, endEpochMs, startEpochMs, isCountUp)
                startForegroundCompat(notification)
            }
        }
        return START_NOT_STICKY
    }

    private fun buildNotification(
        title: String,
        content: String,
        endEpochMs: Long,
        startEpochMs: Long,
        isCountUp: Boolean
    ): Notification {
        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            this,
            OPEN_APP_REQUEST_CODE,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(this, StudyFlowApp.CHANNEL_TIMER)
            .setSmallIcon(R.drawable.ic_stat_studyflow)
            .setContentTitle(title.take(100))
            .setContentText(content.take(160))
            .setColor(ContextCompat.getColor(this, R.color.sf_logo_red))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(contentIntent)

        val now = System.currentTimeMillis()
        if (isCountUp && startEpochMs > 0L) {
            builder
                .setShowWhen(true)
                .setWhen(startEpochMs.coerceAtMost(now))
                .setUsesChronometer(true)
        } else if (!isCountUp && endEpochMs > now) {
            builder
                .setShowWhen(true)
                .setWhen(endEpochMs)
                .setUsesChronometer(true)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                builder.setChronometerCountDown(true)
            }
        } else {
            builder.setShowWhen(false)
        }

        return builder.build()
    }

    private fun startForegroundCompat(notification: Notification) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        } catch (_: Throwable) {
            // Gracefully ignore OEM/background FGS start restrictions; epoch persistence still protects the timer.
            stopSelf()
        }
    }

    private fun stopForegroundCompat() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                stopForeground(STOP_FOREGROUND_REMOVE)
            } else {
                @Suppress("DEPRECATION")
                stopForeground(true)
            }
        } catch (_: Throwable) {
        }
    }

    override fun onDestroy() {
        stopForegroundCompat()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "com.mayank.studyflow.ACTION_TIMER_SERVICE_START"
        const val ACTION_UPDATE = "com.mayank.studyflow.ACTION_TIMER_SERVICE_UPDATE"
        const val ACTION_STOP = "com.mayank.studyflow.ACTION_TIMER_SERVICE_STOP"

        const val EXTRA_TITLE = "extra_timer_title"
        const val EXTRA_CONTENT = "extra_timer_content"
        const val EXTRA_END_EPOCH_MS = "extra_timer_end_epoch_ms"
        const val EXTRA_START_EPOCH_MS = "extra_timer_start_epoch_ms"
        const val EXTRA_IS_COUNT_UP = "extra_timer_is_count_up"

        private const val NOTIFICATION_ID = 44_201
        private const val OPEN_APP_REQUEST_CODE = 44_202

        fun startOrUpdate(
            context: Context,
            title: String,
            content: String,
            endEpochMs: Long,
            startEpochMs: Long,
            isCountUp: Boolean
        ) {
            val intent = Intent(context, FocusTimerService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_TITLE, title)
                putExtra(EXTRA_CONTENT, content)
                putExtra(EXTRA_END_EPOCH_MS, endEpochMs)
                putExtra(EXTRA_START_EPOCH_MS, startEpochMs)
                putExtra(EXTRA_IS_COUNT_UP, isCountUp)
            }
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            } catch (_: Throwable) {
                // Safe fallback if Android blocks FGS start from background state
            }
        }

        fun stop(context: Context) {
            try {
                val intent = Intent(context, FocusTimerService::class.java).apply {
                    action = ACTION_STOP
                }
                context.stopService(intent)
            } catch (_: Throwable) {
            }
        }
    }
}
