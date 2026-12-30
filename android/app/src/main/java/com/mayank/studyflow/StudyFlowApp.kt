package com.mayank.studyflow

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings
import com.google.firebase.messaging.FirebaseMessaging
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors

class StudyFlowApp : Application() {

    override fun onCreate() {
        super.onCreate()
        CrashDiagnostic.install(this)
        createNotificationChannelsSafely()
        configureFirebaseAsync()
    }

    private fun configureFirebaseAsync() {
        val appContext = applicationContext
        try {
            if (FirebaseApp.getApps(appContext).isEmpty()) {
                FirebaseApp.initializeApp(appContext)
            }
        } catch (_: Throwable) {
            // Stay safely in offline mode if google-services.json is missing
        }
        startupExecutor.execute {
            try {
                if (FirebaseApp.getApps(appContext).isNotEmpty()) {
                    val settings = FirebaseFirestoreSettings.Builder()
                        .setLocalCacheSettings(PersistentCacheSettings.newBuilder().build())
                        .build()
                    runCatching {
                        FirebaseFirestore.getInstance().firestoreSettings = settings
                    }
                    runCatching {
                        FirebaseMessaging.getInstance().subscribeToTopic(TOPIC_ALL_USERS)
                    }
                }
            } catch (_: Throwable) {
                // Ignore if Firestore was already configured
            }
        }
    }

    private fun createNotificationChannelsSafely() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        try {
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

            val timerChannel = NotificationChannel(
                CHANNEL_TIMER,
                getString(R.string.timer_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.timer_channel_desc)
                setSound(null, null)
                enableVibration(false)
                setShowBadge(false)
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            }

            val announcementsChannel = NotificationChannel(
                CHANNEL_ANNOUNCEMENTS,
                "Announcements",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Live updates, events, and announcements from StudyFlow."
                enableVibration(true)
                setShowBadge(true)
            }

            manager.createNotificationChannel(remindersChannel)
            manager.createNotificationChannel(alertsChannel)
            manager.createNotificationChannel(timerChannel)
            manager.createNotificationChannel(announcementsChannel)
        } catch (_: Throwable) {
            // Never crash cold launch due to notification channel OEM quirks
        }
    }

    companion object {
        const val CHANNEL_REMINDERS = "studyflow_reminders"
        const val CHANNEL_ALERTS = "studyflow_alerts"
        const val CHANNEL_TIMER = "studyflow_timer"
        const val CHANNEL_ANNOUNCEMENTS = "studyflow_announcements"
        const val TOPIC_ALL_USERS = "all_users"
        private val startupExecutor = Executors.newSingleThreadExecutor()
    }
}

/**
 * Lightweight on-device crash diagnostic recorder backed by SharedPreferences.
 * Saves the exception class, message, and top 6 stack frames synchronously before
 * delegating to Android's default uncaught exception handler.
 */
object CrashDiagnostic {

    private const val PREFS_NAME = "studyflow_crash_diag_prefs"
    private const val KEY_LAST_CRASH = "last_crash_summary"
    private const val MAX_STACK_LINES = 6

    @Volatile
    private var installed = false

    fun install(context: Context) {
        if (installed) return
        installed = true
        val appContext = context.applicationContext
        val previousHandler = try {
            Thread.getDefaultUncaughtExceptionHandler()
        } catch (_: Throwable) {
            null
        }

        try {
            Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
                try {
                    saveCrash(appContext, thread.name, throwable)
                } catch (_: Throwable) {
                    // Never mask original exception inside handler
                }
                previousHandler?.uncaughtException(thread, throwable)
            }
        } catch (_: Throwable) {
            // Safe no-op if security manager forbids replacing handler
        }
    }

    fun recordNonFatal(context: Context, tag: String, throwable: Throwable) {
        try {
            saveCrash(context.applicationContext, tag, throwable)
        } catch (_: Throwable) {
        }
    }

    private fun saveCrash(context: Context, source: String, throwable: Throwable) {
        val timestamp = try {
            SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
        } catch (_: Throwable) {
            ""
        }
        val excClass = throwable::class.java.name
        val message = throwable.message?.take(400).orEmpty().ifBlank { "(no message)" }
        val topFrames = throwable.stackTrace
            .take(MAX_STACK_LINES)
            .joinToString("\n") { frame -> "  at $frame" }
        val causeLine = throwable.cause?.let { cause ->
            "\nCaused by: ${cause::class.java.name}: ${cause.message?.take(220).orEmpty()}"
        }.orEmpty()

        val summary = buildString {
            if (timestamp.isNotBlank()) append("Time: $timestamp\n")
            append("Version: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})\n")
            append("Thread: $source\n")
            append("$excClass: $message\n")
            if (topFrames.isNotBlank()) append(topFrames)
            if (causeLine.isNotBlank()) append(causeLine)
        }

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_LAST_CRASH, summary).commit()
    }

    fun getLastCrash(context: Context): String? {
        return try {
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.getString(KEY_LAST_CRASH, null)?.takeIf { it.isNotBlank() }
        } catch (_: Throwable) {
            null
        }
    }

    fun clear(context: Context) {
        try {
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit().remove(KEY_LAST_CRASH).apply()
        } catch (_: Throwable) {
        }
    }
}
