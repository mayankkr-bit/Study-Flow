package com.mayank.studyflow

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != ACTION_REMINDER) return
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

    companion object {
        const val ACTION_REMINDER = "com.mayank.studyflow.ACTION_STUDY_REMINDER"
        const val EXTRA_ID = "extra_reminder_id"
        const val EXTRA_TITLE = "extra_reminder_title"
        const val EXTRA_TIME = "extra_reminder_time"
    }
}
