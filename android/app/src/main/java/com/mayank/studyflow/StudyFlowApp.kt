package com.mayank.studyflow

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings

class StudyFlowApp : Application() {

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
        configureFirebaseSafely()
    }

    private fun configureFirebaseSafely() {
        runCatching {
            val apps = FirebaseApp.getApps(this)
            if (apps.isEmpty()) {
                FirebaseApp.initializeApp(this)
            }
            if (FirebaseApp.getApps(this).isNotEmpty()) {
                val settings = FirebaseFirestoreSettings.Builder()
                    .setLocalCacheSettings(PersistentCacheSettings.newBuilder().build())
                    .build()
                FirebaseFirestore.getInstance().firestoreSettings = settings
            }
        }
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = getSystemService(NotificationManager::class.java) ?: return

        val remindersChannel = NotificationChannel(
            CHANNEL_REMINDERS,
            "Study Reminders",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Daily study reminder notifications scheduled inside StudyFlow."
            enableVibration(true)
            setShowBadge(true)
        }

        val alertsChannel = NotificationChannel(
            CHANNEL_ALERTS,
            "Session Alerts",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Focus timer completion and StudyFlow alert notifications."
            enableVibration(true)
            setShowBadge(true)
        }

        manager.createNotificationChannel(remindersChannel)
        manager.createNotificationChannel(alertsChannel)
    }

    companion object {
        const val CHANNEL_REMINDERS = "studyflow_reminders"
        const val CHANNEL_ALERTS = "studyflow_alerts"
    }
}
