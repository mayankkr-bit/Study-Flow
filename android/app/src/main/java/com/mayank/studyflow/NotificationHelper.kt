package com.mayank.studyflow

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

object NotificationHelper {

    private const val PREFS_NAME = "studyflow_reminders_prefs"
    private const val KEY_REMINDERS_JSON = "reminders_json"
    private const val KEY_SCHEDULED_IDS = "scheduled_request_codes"
    private const val KEY_TIMER_END_ALARM_MS = "timer_end_alarm_ms"
    private const val KEY_TIMER_END_ALARM_IS_BREAK = "timer_end_alarm_is_break"
    private const val KEY_TIMER_END_ALARM_TITLE = "timer_end_alarm_title"
    private const val KEY_TIMER_END_ALARM_BODY = "timer_end_alarm_body"
    private const val KEY_STREAK_SHIELD_TITLE = "streak_shield_title"
    private const val KEY_STREAK_SHIELD_BODY = "streak_shield_body"
    private const val KEY_STREAK_SHIELD_STREAK = "streak_shield_streak"
    const val EXTRA_ACTION_ROUTE = "sf_action_route"

    fun hasNotificationPermission(context: Context): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                NotificationManagerCompat.from(context).areNotificationsEnabled()
            }
        } catch (_: Throwable) {
            false
        }
    }

    fun showNotification(
        context: Context,
        title: String,
        body: String,
        tag: String = "",
        channelId: String = StudyFlowApp.CHANNEL_ALERTS,
        actionRoute: String = ""
    ) {
        if (!hasNotificationPermission(context)) return

        val safeTitle = title.ifBlank { "StudyFlow" }.take(120)
        val safeBody = body.take(360)

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (actionRoute.isNotBlank()) {
                putExtra(EXTRA_ACTION_ROUTE, actionRoute.trim())
            }
        }
        val requestCode = if (actionRoute.isNotBlank()) actionRoute.hashCode() else 0
        val contentIntent = PendingIntent.getActivity(
            context,
            requestCode,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_stat_studyflow)
            .setContentTitle(safeTitle)
            .setContentText(safeBody)
            .setStyle(NotificationCompat.BigTextStyle().bigText(safeBody))
            .setColor(ContextCompat.getColor(context, R.color.sf_logo_red))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return
        val notifId = if (tag.isNotBlank()) tag.hashCode() else (System.currentTimeMillis() and 0x7FFFFFFF).toInt()
        manager.notify(notifId, notification)
    }

    fun syncReminders(context: Context, jsonArrayString: String) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return

        // Cancel previously scheduled reminder alarms
        val previousCodes = try {
            prefs.getStringSet(KEY_SCHEDULED_IDS, emptySet()).orEmpty()
        } catch (_: Throwable) {
            try {
                prefs.edit().remove(KEY_SCHEDULED_IDS).apply()
            } catch (_: Throwable) {
            }
            emptySet()
        }
        for (codeStr in previousCodes) {
            val code = codeStr.toIntOrNull() ?: continue
            try {
                val pi = buildReminderPendingIntent(context, code, "", "", "", false)
                if (pi != null) {
                    alarmManager.cancel(pi)
                    pi.cancel()
                }
            } catch (_: Throwable) {
            }
        }

        val parsed = try {
            JSONArray(jsonArrayString)
        } catch (_: Exception) {
            JSONArray()
        }

        val newCodes = mutableSetOf<String>()
        for (i in 0 until parsed.length()) {
            val item: JSONObject = parsed.optJSONObject(i) ?: continue
            val enabled = item.optBoolean("enabled", true)
            if (!enabled) continue

            val id = item.optString("id", "rem_$i").ifBlank { "rem_$i" }
            val title = item.optString("title", "Study Session").ifBlank { "Study Session" }.take(100)
            val time = item.optString("time", "").trim()
            val triggerAt = nextTriggerMillis(time) ?: continue

            val requestCode = stableRequestCode(id)
            scheduleAlarm(context, alarmManager, requestCode, id, title, time, triggerAt)
            newCodes.add(requestCode.toString())
        }

        prefs.edit()
            .putString(KEY_REMINDERS_JSON, parsed.toString())
            .putStringSet(KEY_SCHEDULED_IDS, newCodes)
            .commit()
    }

    /**
     * Re-schedules every enabled reminder, the saved streak-shield nudge (if still active today),
     * and any running focus/break end alarm after device reboot, app update, or clock/timezone change.
     */
    fun rescheduleAllFromPrefs(context: Context) {
        try {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val json = prefs.getString(KEY_REMINDERS_JSON, "[]").orEmpty().ifBlank { "[]" }
            syncReminders(context, json)

            val shieldStreak = prefs.getInt(KEY_STREAK_SHIELD_STREAK, 0)
            if (shieldStreak >= 2) {
                val statePrefs = context.getSharedPreferences("studyflow_prefs", Context.MODE_PRIVATE)
                val todayMinutes = try {
                    val raw = statePrefs.getString("studyflow_step6_v1", null)
                    val root = if (!raw.isNullOrBlank()) JSONObject(raw) else JSONObject()
                    val cal = Calendar.getInstance()
                    val todayKey = "%04d-%02d-%02d".format(
                        cal.get(Calendar.YEAR),
                        cal.get(Calendar.MONTH) + 1,
                        cal.get(Calendar.DAY_OF_MONTH)
                    )
                    root.optJSONObject("dailyMinutes")?.optInt(todayKey, 0) ?: 0
                } catch (_: Throwable) {
                    0
                }
                scheduleStreakShieldReminder(
                    context = context,
                    streakDays = shieldStreak,
                    todayMinutes = todayMinutes,
                    title = prefs.getString(KEY_STREAK_SHIELD_TITLE, "Keep your streak alive").orEmpty(),
                    body = prefs.getString(KEY_STREAK_SHIELD_BODY, "Even a quick 10m sprint counts today!").orEmpty()
                )
            }

            val endMs = prefs.getLong(KEY_TIMER_END_ALARM_MS, 0L)
            if (endMs > System.currentTimeMillis() + 500L) {
                val isBreak = prefs.getBoolean(KEY_TIMER_END_ALARM_IS_BREAK, false)
                val title = prefs.getString(KEY_TIMER_END_ALARM_TITLE, "").orEmpty()
                val body = prefs.getString(KEY_TIMER_END_ALARM_BODY, "").orEmpty()
                scheduleTimerEndAlarm(context, endMs, isBreak, title, body)
            }
        } catch (_: Throwable) {
        }
    }

    fun rescheduleSingleReminder(context: Context, id: String, title: String, time: String) {
        if (time.isBlank()) return
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val triggerAt = nextTriggerMillis(time, forceNextDay = true) ?: return
        val requestCode = stableRequestCode(id)
        scheduleAlarm(context, alarmManager, requestCode, id, title, time, triggerAt)
    }

    private fun scheduleAlarm(
        context: Context,
        alarmManager: AlarmManager,
        requestCode: Int,
        id: String,
        title: String,
        time: String,
        triggerAtMillis: Long
    ) {
        val pi = buildReminderPendingIntent(context, requestCode, id, title, time, true) ?: return
        try {
            val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                alarmManager.canScheduleExactAlarms()
            } else {
                true
            }
            if (canExact) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
        }
    }

    private fun buildReminderPendingIntent(
        context: Context,
        requestCode: Int,
        id: String,
        title: String,
        time: String,
        createIfMissing: Boolean
    ): PendingIntent? {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ReminderReceiver.ACTION_REMINDER
            putExtra(ReminderReceiver.EXTRA_ID, id)
            putExtra(ReminderReceiver.EXTRA_TITLE, title)
            putExtra(ReminderReceiver.EXTRA_TIME, time)
        }
        val flags = if (createIfMissing) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        } else {
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        }
        return PendingIntent.getBroadcast(context, requestCode, intent, flags)
    }

    private fun nextTriggerMillis(time: String, forceNextDay: Boolean = false): Long? {
        val parts = time.split(":")
        if (parts.size != 2) return null
        val hour = parts[0].toIntOrNull() ?: return null
        val minute = parts[1].toIntOrNull() ?: return null
        if (hour !in 0..23 || minute !in 0..59) return null

        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (forceNextDay || target.timeInMillis <= now.timeInMillis + 1_000L) {
            target.add(Calendar.DAY_OF_YEAR, 1)
        }
        return target.timeInMillis
    }

    fun scheduleAwayNudge(
        context: Context,
        title: String,
        body: String,
        delayMs: Long = 15_000L
    ) {
        if (!hasNotificationPermission(context)) return
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ReminderReceiver.ACTION_AWAY_NUDGE
            putExtra(ReminderReceiver.EXTRA_TITLE, title)
            putExtra(ReminderReceiver.EXTRA_BODY, body)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            AWAY_NUDGE_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val triggerAt = System.currentTimeMillis() + delayMs
        try {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        } catch (_: SecurityException) {
        }
    }

    fun cancelAwayNudge(context: Context) {
        try {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val intent = Intent(context, ReminderReceiver::class.java).apply {
                action = ReminderReceiver.ACTION_AWAY_NUDGE
            }
            val pi = PendingIntent.getBroadcast(
                context,
                AWAY_NUDGE_REQUEST_CODE,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pi != null) {
                alarmManager.cancel(pi)
                pi.cancel()
            }
        } catch (_: Throwable) {
        }
        try {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            manager?.cancel("away_buddy_nudge".hashCode())
        } catch (_: Throwable) {
        }
    }

    fun scheduleStreakShieldReminder(
        context: Context,
        streakDays: Int,
        todayMinutes: Int,
        title: String,
        body: String
    ) {
        if (streakDays < 2 || todayMinutes > 0 || !hasNotificationPermission(context)) {
            cancelStreakShieldReminder(context)
            return
        }
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 20)
            set(Calendar.MINUTE, 30)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (target.timeInMillis <= now.timeInMillis + 60_000L) {
            // 8:30 PM has already passed today — do not fire late tonight
            cancelStreakShieldReminder(context)
            return
        }
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ReminderReceiver.ACTION_STREAK_SHIELD
            putExtra(ReminderReceiver.EXTRA_TITLE, title)
            putExtra(ReminderReceiver.EXTRA_BODY, body)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            STREAK_SHIELD_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        try {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit()
                .putInt(KEY_STREAK_SHIELD_STREAK, streakDays)
                .putString(KEY_STREAK_SHIELD_TITLE, title)
                .putString(KEY_STREAK_SHIELD_BODY, body)
                .commit()
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, target.timeInMillis, pi)
        } catch (_: SecurityException) {
        }
    }

    fun cancelStreakShieldReminder(context: Context) {
        try {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit().remove(KEY_STREAK_SHIELD_STREAK).commit()
        } catch (_: Throwable) {
        }
        try {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val intent = Intent(context, ReminderReceiver::class.java).apply {
                action = ReminderReceiver.ACTION_STREAK_SHIELD
            }
            val pi = PendingIntent.getBroadcast(
                context,
                STREAK_SHIELD_REQUEST_CODE,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pi != null) {
                alarmManager.cancel(pi)
                pi.cancel()
            }
        } catch (_: Throwable) {
        }
        try {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            manager?.cancel("streak_shield_reminder".hashCode())
        } catch (_: Throwable) {
        }
    }

    fun scheduleTimerEndAlarm(
        context: Context,
        endEpochMs: Long,
        isBreak: Boolean,
        title: String = if (isBreak) "Break is over" else "Focus session complete!",
        body: String = if (isBreak) "Ready for your next focus sprint?" else "Great work! Open StudyFlow to save your session."
    ) {
        val now = System.currentTimeMillis()
        if (endEpochMs <= now + 500L) {
            cancelTimerEndAlarm(context)
            return
        }
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putLong(KEY_TIMER_END_ALARM_MS, endEpochMs)
            .putBoolean(KEY_TIMER_END_ALARM_IS_BREAK, isBreak)
            .putString(KEY_TIMER_END_ALARM_TITLE, title)
            .putString(KEY_TIMER_END_ALARM_BODY, body)
            .commit()

        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ReminderReceiver.ACTION_TIMER_END
            putExtra(ReminderReceiver.EXTRA_IS_BREAK, isBreak)
            putExtra(ReminderReceiver.EXTRA_END_EPOCH_MS, endEpochMs)
            putExtra(ReminderReceiver.EXTRA_TITLE, title)
            putExtra(ReminderReceiver.EXTRA_BODY, body)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            TIMER_END_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        try {
            val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                alarmManager.canScheduleExactAlarms()
            } else {
                true
            }
            if (canExact) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, endEpochMs, pi)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, endEpochMs, pi)
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, endEpochMs, pi)
        }
    }

    fun cancelTimerEndAlarm(context: Context) {
        clearTimerEndAlarmMetadata(context)
        try {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val intent = Intent(context, ReminderReceiver::class.java).apply {
                action = ReminderReceiver.ACTION_TIMER_END
            }
            val pi = PendingIntent.getBroadcast(
                context,
                TIMER_END_REQUEST_CODE,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pi != null) {
                alarmManager.cancel(pi)
                pi.cancel()
            }
        } catch (_: Throwable) {
        }
        try {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            manager?.cancel("focus_timer_end".hashCode())
        } catch (_: Throwable) {
        }
    }

    fun clearTimerEndAlarmMetadata(context: Context) {
        try {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit()
                .remove(KEY_TIMER_END_ALARM_MS)
                .remove(KEY_TIMER_END_ALARM_IS_BREAK)
                .remove(KEY_TIMER_END_ALARM_TITLE)
                .remove(KEY_TIMER_END_ALARM_BODY)
                .commit()
        } catch (_: Throwable) {
        }
    }

    fun shouldFireTimerEndAlarm(context: Context, expectedEndEpochMs: Long): Boolean {
        return try {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val scheduledEndMs = prefs.getLong(KEY_TIMER_END_ALARM_MS, 0L)
            if (scheduledEndMs <= 0L) return false
            if (expectedEndEpochMs > 0L && kotlin.math.abs(scheduledEndMs - expectedEndEpochMs) > 2_000L) {
                return false
            }
            val statePrefs = context.getSharedPreferences("studyflow_prefs", Context.MODE_PRIVATE)
            val running = statePrefs.getBoolean("timer_running", false)
            val endEpoch = statePrefs.getLong("timer_end_epoch_ms", 0L)
            running && endEpoch > 0L && System.currentTimeMillis() >= endEpoch - 5_000L
        } catch (_: Throwable) {
            false
        }
    }

    private const val AWAY_NUDGE_REQUEST_CODE = 99_401
    private const val STREAK_SHIELD_REQUEST_CODE = 99_402
    private const val TIMER_END_REQUEST_CODE = 99_403

    private fun stableRequestCode(id: String): Int {
        return 10_000 + ((id.hashCode() and 0x7FFFFFFF) % 80_000)
    }
}
