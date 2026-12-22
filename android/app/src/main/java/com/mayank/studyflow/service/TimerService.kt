package com.mayank.studyflow.service

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import com.mayank.studyflow.MainActivity
import com.mayank.studyflow.R
import com.mayank.studyflow.StudyFlowApp
import com.mayank.studyflow.audio.SoundEngine
import com.mayank.studyflow.data.AmbientSound
import com.mayank.studyflow.data.ChimeSound
import com.mayank.studyflow.data.TimerMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Foreground Service keeping StudyFlow's Focus, Timer Mode, and Break sessions
 * accurate with a live countdown notification, ambient audio playback, WakeLock,
 * and AlarmManager backup so end chimes fire even when locked or closed.
 */
class TimerService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var tickJob: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        ensureChannels()
        when (intent?.action) {
            ACTION_START -> {
                val mode = TimerMode.entries.firstOrNull {
                    it.name == intent.getStringExtra(EXTRA_MODE)
                } ?: TimerMode.FOCUS
                val totalSec = intent.getIntExtra(EXTRA_TOTAL_SECONDS, 25 * 60).coerceAtLeast(60)
                val ambient = AmbientSound.entries.firstOrNull {
                    it.id == intent.getStringExtra(EXTRA_AMBIENT)
                } ?: AmbientSound.OFF
                val chime = ChimeSound.entries.firstOrNull {
                    it.id == intent.getStringExtra(EXTRA_CHIME)
                } ?: ChimeSound.CLASSIC_BELL
                val soundOn = intent.getBooleanExtra(EXTRA_SOUND_ENABLED, true)
                val volume = intent.getFloatExtra(EXTRA_VOLUME, 0.7f).coerceIn(0f, 1f)
                val taskId = intent.getStringExtra(EXTRA_TASK_ID)
                val subjectId = intent.getStringExtra(EXTRA_SUBJECT_ID)

                startTimer(mode, totalSec, ambient, volume, chime, soundOn, taskId, subjectId)
            }
            ACTION_PAUSE -> pauseTimer()
            ACTION_RESUME -> resumeTimer()
            ACTION_STOP -> stopTimer(recordIfEligible = intent.getBooleanExtra(EXTRA_RECORD, false))
            ACTION_UPDATE_AUDIO -> {
                val ambient = AmbientSound.entries.firstOrNull {
                    it.id == intent.getStringExtra(EXTRA_AMBIENT)
                } ?: AmbientSound.OFF
                val chime = ChimeSound.entries.firstOrNull {
                    it.id == intent.getStringExtra(EXTRA_CHIME)
                } ?: ChimeSound.CLASSIC_BELL
                val soundOn = intent.getBooleanExtra(EXTRA_SOUND_ENABLED, true)
                val volume = intent.getFloatExtra(EXTRA_VOLUME, 0.7f).coerceIn(0f, 1f)
                TimerStateHolder.update {
                    it.copy(
                        ambientSound = ambient,
                        ambientVolume = volume,
                        chimeSound = chime,
                        soundEnabled = soundOn
                    )
                }
                SoundEngine.setAmbientVolume(volume)
                val snap = TimerStateHolder.timer.value
                if (snap.isRunning && soundOn && volume > 0.01f) SoundEngine.startAmbient(ambient, volume) else SoundEngine.stopAmbient()
            }
        }
        return START_STICKY
    }

    private fun startTimer(
        mode: TimerMode,
        totalSec: Int,
        ambient: AmbientSound,
        volume: Float,
        chime: ChimeSound,
        soundOn: Boolean,
        taskId: String?,
        subjectId: String?
    ) {
        val now = System.currentTimeMillis()
        val endAt = if (mode == TimerMode.TIMER) 0L else now + totalSec * 1000L
        TimerStateHolder.update {
            it.copy(
                mode = mode,
                totalSeconds = totalSec,
                remainingSeconds = totalSec,
                elapsedSeconds = 0,
                isRunning = true,
                isPaused = false,
                startedAtMs = now,
                endAtMs = endAt,
                taskId = taskId,
                subjectId = subjectId,
                ambientSound = ambient,
                ambientVolume = volume,
                chimeSound = chime,
                soundEnabled = soundOn
            )
        }
        acquireWakeLock()
        startForegroundSafe(buildOngoingNotification(TimerStateHolder.timer.value))
        if (soundOn && volume > 0.01f) SoundEngine.startAmbient(ambient, volume) else SoundEngine.stopAmbient()
        if (mode != TimerMode.TIMER) {
            scheduleBackupAlarm(endAt, chime, mode, soundOn, totalSec / 60)
        }
        startTickLoop()
    }

    private fun pauseTimer() {
        tickJob?.cancel()
        cancelBackupAlarm()
        SoundEngine.stopAmbient()
        releaseWakeLock()
        TimerStateHolder.update { it.copy(isRunning = false, isPaused = true) }
        updateNotification(TimerStateHolder.timer.value)
    }

    private fun resumeTimer() {
        val snap = TimerStateHolder.timer.value
        if (!snap.isPaused) return
        val now = System.currentTimeMillis()
        val newEnd = if (snap.mode == TimerMode.TIMER) 0L else now + snap.remainingSeconds * 1000L
        TimerStateHolder.update { it.copy(isRunning = true, isPaused = false, endAtMs = newEnd) }
        acquireWakeLock()
        if (snap.soundEnabled && snap.ambientVolume > 0.01f) SoundEngine.startAmbient(snap.ambientSound, snap.ambientVolume)
        if (snap.mode != TimerMode.TIMER) {
            scheduleBackupAlarm(newEnd, snap.chimeSound, snap.mode, snap.soundEnabled, snap.totalSeconds / 60)
        }
        startTickLoop()
    }

    private fun stopTimer(recordIfEligible: Boolean) {
        tickJob?.cancel()
        cancelBackupAlarm()
        SoundEngine.stopAmbient()
        releaseWakeLock()
        val snap = TimerStateHolder.timer.value
        if (recordIfEligible && snap.mode == TimerMode.TIMER) {
            val mins = snap.elapsedSeconds / 60
            if (mins >= 10) {
                (application as? StudyFlowApp)?.repository?.recordSession(
                    minutes = mins,
                    mode = snap.mode,
                    taskId = snap.taskId,
                    subjectId = snap.subjectId,
                    startedAtMs = snap.startedAtMs
                )
                TimerStateHolder.update {
                    it.copy(
                        isRunning = false,
                        isPaused = false,
                        elapsedSeconds = 0,
                        remainingSeconds = it.totalSeconds,
                        sessionCompletedTrigger = System.currentTimeMillis(),
                        lastCompletedMinutes = mins,
                        lastCompletedMode = snap.mode
                    )
                }
                stopForegroundAndSelf()
                return
            }
        }
        TimerStateHolder.update {
            it.copy(
                isRunning = false,
                isPaused = false,
                elapsedSeconds = 0,
                remainingSeconds = it.totalSeconds
            )
        }
        stopForegroundAndSelf()
    }

    private fun startTickLoop() {
        tickJob?.cancel()
        tickJob = scope.launch {
            while (isActive) {
                delay(1000L)
                val snap = TimerStateHolder.timer.value
                if (!snap.isRunning) break
                if (snap.mode == TimerMode.TIMER) {
                    val nextElapsed = snap.elapsedSeconds + 1
                    TimerStateHolder.update { it.copy(elapsedSeconds = nextElapsed) }
                    updateNotification(TimerStateHolder.timer.value)
                } else {
                    val remain = ((snap.endAtMs - System.currentTimeMillis() + 500L) / 1000L)
                        .toInt()
                        .coerceAtLeast(0)
                    val elapsed = (snap.totalSeconds - remain).coerceAtLeast(0)
                    TimerStateHolder.update {
                        it.copy(remainingSeconds = remain, elapsedSeconds = elapsed)
                    }
                    if (remain <= 0) {
                        completeCountdown(snap)
                        break
                    } else {
                        updateNotification(TimerStateHolder.timer.value)
                    }
                }
            }
        }
    }

    private fun completeCountdown(snap: ActiveTimerSnapshot) {
        cancelBackupAlarm()
        SoundEngine.stopAmbient()
        releaseWakeLock()
        val mins = (snap.totalSeconds / 60).coerceAtLeast(1)
        (application as? StudyFlowApp)?.repository?.recordSession(
            minutes = mins,
            mode = snap.mode,
            taskId = snap.taskId,
            subjectId = snap.subjectId,
            startedAtMs = snap.startedAtMs
        )
        if (snap.soundEnabled) {
            SoundEngine.playChime(snap.chimeSound)
        }
        TimerStateHolder.update {
            it.copy(
                isRunning = false,
                isPaused = false,
                remainingSeconds = it.totalSeconds,
                elapsedSeconds = 0,
                sessionCompletedTrigger = System.currentTimeMillis(),
                lastCompletedMinutes = mins,
                lastCompletedMode = snap.mode
            )
        }
        stopForegroundAndSelf()
    }

    private fun scheduleBackupAlarm(
        triggerAtMs: Long,
        chime: ChimeSound,
        mode: TimerMode,
        soundOn: Boolean,
        minutes: Int
    ) {
        try {
            val am = getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val pi = alarmPendingIntent(chime, mode, soundOn, minutes)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !am.canScheduleExactAlarms()) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, pi)
            } else {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, pi)
            }
        } catch (_: Exception) {
        }
    }

    private fun cancelBackupAlarm() {
        try {
            val am = getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val intent = Intent(this, TimerEndReceiver::class.java)
            val pi = PendingIntent.getBroadcast(
                this,
                3003,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            am.cancel(pi)
        } catch (_: Exception) {
        }
    }

    private fun alarmPendingIntent(
        chime: ChimeSound,
        mode: TimerMode,
        soundOn: Boolean,
        minutes: Int
    ): PendingIntent {
        val intent = Intent(this, TimerEndReceiver::class.java).apply {
            putExtra(TimerEndReceiver.EXTRA_CHIME_ID, chime.id)
            putExtra(TimerEndReceiver.EXTRA_MODE_NAME, mode.name)
            putExtra(TimerEndReceiver.EXTRA_SOUND_ENABLED, soundOn)
            putExtra(TimerEndReceiver.EXTRA_MINUTES, minutes)
        }
        return PendingIntent.getBroadcast(
            this,
            3003,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun startForegroundSafe(notification: Notification) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(
                    NOTIF_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                )
            } else {
                startForeground(NOTIF_ID, notification)
            }
        } catch (_: Exception) {
        }
    }

    private fun stopForegroundAndSelf() {
        try {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } catch (_: Exception) {
        }
        stopSelf()
    }

    private fun buildOngoingNotification(snap: ActiveTimerSnapshot): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            this,
            1001,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val secs = if (snap.mode == TimerMode.TIMER) snap.elapsedSeconds else snap.remainingSeconds
        val timeText = formatMmSs(secs)
        val stateLabel = when {
            snap.isPaused -> "Paused"
            snap.mode == TimerMode.BREAK -> "Break"
            snap.mode == TimerMode.TIMER -> "Timer Mode"
            else -> "Focusing"
        }
        return NotificationCompat.Builder(this, getString(R.string.timer_channel_id))
            .setSmallIcon(R.drawable.ic_stat_studyflow)
            .setContentTitle("StudyFlow • $stateLabel")
            .setContentText(timeText)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setContentIntent(pi)
            .build()
    }

    private fun updateNotification(snap: ActiveTimerSnapshot) {
        try {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            nm?.notify(NOTIF_ID, buildOngoingNotification(snap))
        } catch (_: Exception) {
        }
    }

    private fun ensureChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val timerId = getString(R.string.timer_channel_id)
            if (nm.getNotificationChannel(timerId) == null) {
                nm.createNotificationChannel(
                    NotificationChannel(
                        timerId,
                        getString(R.string.timer_channel_name),
                        NotificationManager.IMPORTANCE_LOW
                    ).apply {
                        description = getString(R.string.timer_channel_desc)
                        setShowBadge(false)
                    }
                )
            }
        }
    }

    private fun acquireWakeLock() {
        try {
            if (wakeLock?.isHeld == true) return
            val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager
            wakeLock = pm?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "StudyFlow:TimerLock")
            wakeLock?.acquire(3 * 60 * 60 * 1000L)
        } catch (_: Exception) {
        }
    }

    private fun releaseWakeLock() {
        try {
            if (wakeLock?.isHeld == true) wakeLock?.release()
        } catch (_: Exception) {
        }
    }

    override fun onDestroy() {
        tickJob?.cancel()
        SoundEngine.stopAmbient()
        releaseWakeLock()
        super.onDestroy()
    }

    companion object {
        const val NOTIF_ID = 1001
        const val ACTION_START = "com.mayank.studyflow.ACTION_START"
        const val ACTION_PAUSE = "com.mayank.studyflow.ACTION_PAUSE"
        const val ACTION_RESUME = "com.mayank.studyflow.ACTION_RESUME"
        const val ACTION_STOP = "com.mayank.studyflow.ACTION_STOP"
        const val ACTION_UPDATE_AUDIO = "com.mayank.studyflow.ACTION_UPDATE_AUDIO"

        const val EXTRA_MODE = "extra_mode"
        const val EXTRA_TOTAL_SECONDS = "extra_total_seconds"
        const val EXTRA_AMBIENT = "extra_ambient"
        const val EXTRA_VOLUME = "extra_volume"
        const val EXTRA_CHIME = "extra_chime"
        const val EXTRA_SOUND_ENABLED = "extra_sound_enabled"
        const val EXTRA_TASK_ID = "extra_task_id"
        const val EXTRA_SUBJECT_ID = "extra_subject_id"
        const val EXTRA_RECORD = "extra_record"

        fun formatMmSs(totalSeconds: Int): String {
            val s = totalSeconds.coerceAtLeast(0)
            val h = s / 3600
            val m = (s % 3600) / 60
            val sec = s % 60
            return if (h > 0) "%d:%02d:%02d".format(h, m, sec) else "%02d:%02d".format(m, sec)
        }
    }
}
