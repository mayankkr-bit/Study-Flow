package com.mayank.studyflow.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.mayank.studyflow.MainActivity
import com.mayank.studyflow.R
import com.mayank.studyflow.audio.SoundEngine
import com.mayank.studyflow.data.ChimeSound
import com.mayank.studyflow.data.TimerMode

/**
 * AlarmManager backup receiver guaranteeing the selected session-end chime and
 * heads-up notification fire even if the screen is locked or StudyFlow was closed.
 */
class TimerEndReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val chimeId = intent.getStringExtra(EXTRA_CHIME_ID) ?: ChimeSound.CLASSIC_BELL.id
        val modeName = intent.getStringExtra(EXTRA_MODE_NAME) ?: TimerMode.FOCUS.name
        val soundOn = intent.getBooleanExtra(EXTRA_SOUND_ENABLED, true)
        val minutes = intent.getIntExtra(EXTRA_MINUTES, 25)

        val chime = ChimeSound.entries.firstOrNull { it.id == chimeId } ?: ChimeSound.CLASSIC_BELL
        val mode = TimerMode.entries.firstOrNull { it.name == modeName } ?: TimerMode.FOCUS

        SoundEngine.stopAmbient()
        if (soundOn) {
            SoundEngine.playChime(chime)
        }
        vibrateBrief(context)
        postCompletionNotification(context, mode, minutes)
    }

    private fun vibrateBrief(context: Context) {
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 180, 90, 220), -1))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(250L)
            }
        } catch (_: Exception) {
        }
    }

    private fun postCompletionNotification(context: Context, mode: TimerMode, minutes: Int) {
        try {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            val channelId = context.getString(R.string.notif_channel_id)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && nm?.getNotificationChannel(channelId) == null) {
                nm?.createNotificationChannel(
                    NotificationChannel(
                        channelId,
                        context.getString(R.string.notif_channel_name),
                        NotificationManager.IMPORTANCE_HIGH
                    ).apply {
                        description = context.getString(R.string.notif_channel_desc)
                        enableVibration(true)
                    }
                )
            }
            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pending = PendingIntent.getActivity(
                context,
                2002,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val title = if (mode == TimerMode.BREAK) "Break finished!" else "Session complete!"
            val body = if (mode == TimerMode.BREAK) {
                "Ready to jump back into focus?"
            } else {
                "Great job — $minutes min logged to StudyFlow."
            }
            val notif = NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.drawable.ic_stat_studyflow)
                .setContentTitle(title)
                .setContentText(body)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setAutoCancel(true)
                .setContentIntent(pending)
                .build()
            NotificationManagerCompat.from(context).notify(2002, notif)
        } catch (_: SecurityException) {
        } catch (_: Exception) {
        }
    }

    companion object {
        const val EXTRA_CHIME_ID = "extra_chime_id"
        const val EXTRA_MODE_NAME = "extra_mode_name"
        const val EXTRA_SOUND_ENABLED = "extra_sound_enabled"
        const val EXTRA_MINUTES = "extra_minutes"
    }
}
