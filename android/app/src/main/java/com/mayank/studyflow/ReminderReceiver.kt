package com.mayank.studyflow

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        when (intent?.action) {
            ACTION_REMINDER -> {
                val id = intent.getStringExtra(EXTRA_ID).orEmpty().ifBlank { "studyflow_reminder" }
                val title = intent.getStringExtra(EXTRA_TITLE).orEmpty().ifBlank { "Study Session" }
                val time = intent.getStringExtra(EXTRA_TIME).orEmpty()

                NotificationHelper.showNotification(
                    context = context,
                    title = "StudyFlow Reminder",
                    body = "Time for: $title",
                    tag = "rem_$id",
                    channelId = StudyFlowApp.CHANNEL_REMINDERS
                )

                if (time.isNotBlank()) {
                    NotificationHelper.rescheduleSingleReminder(context, id, title, time)
                }
            }
            ACTION_AWAY_NUDGE -> {
                val title = intent.getStringExtra(EXTRA_TITLE).orEmpty().ifBlank { "Study Buddy" }
                val body = intent.getStringExtra(EXTRA_BODY).orEmpty()
                    .ifBlank { "Your sprint is still running — come back when ready!" }
                NotificationHelper.showNotification(
                    context = context,
                    title = title,
                    body = body,
                    tag = "away_buddy_nudge",
                    channelId = StudyFlowApp.CHANNEL_ALERTS
                )
            }
            ACTION_STREAK_SHIELD -> {
                val title = intent.getStringExtra(EXTRA_TITLE).orEmpty().ifBlank { "Keep your streak alive" }
                val body = intent.getStringExtra(EXTRA_BODY).orEmpty()
                    .ifBlank { "Even a quick 10m sprint counts today!" }
                NotificationHelper.showNotification(
                    context = context,
                    title = title,
                    body = body,
                    tag = "streak_shield_reminder",
                    channelId = StudyFlowApp.CHANNEL_REMINDERS
                )
            }
        }
    }

    companion object {
        const val ACTION_REMINDER = "com.mayank.studyflow.ACTION_STUDY_REMINDER"
        const val ACTION_AWAY_NUDGE = "com.mayank.studyflow.ACTION_AWAY_NUDGE"
        const val ACTION_STREAK_SHIELD = "com.mayank.studyflow.ACTION_STREAK_SHIELD"
        const val EXTRA_ID = "extra_reminder_id"
        const val EXTRA_TITLE = "extra_reminder_title"
        const val EXTRA_BODY = "extra_reminder_body"
        const val EXTRA_TIME = "extra_reminder_time"
    }
}
