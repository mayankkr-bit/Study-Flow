package com.mayank.studyflow

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.WindowManager
import android.webkit.JavascriptInterface
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat

/**
 * Native bridge exposed to StudyFlow's offline WebView under both:
 *  - window.AndroidBridge (used directly by StudyFlow's existing rewarded ad trigger)
 *  - window.StudyFlowNative (clean alias for StudyFlow native utilities)
 */
class StudyFlowJsBridge(
    private val activity: MainActivity,
    private val onShowRewardedAd: (rewardKey: String) -> Unit,
    private val isRewardedReady: () -> Boolean,
    private val onBannerVisibilityRequest: (visible: Boolean) -> Unit
) {
    private val mainHandler = Handler(Looper.getMainLooper())

    @JavascriptInterface
    fun isNativeApp(): Boolean = true

    @JavascriptInterface
    fun getAppVersion(): String = BuildConfig.VERSION_NAME

    @JavascriptInterface
    fun getVersionCode(): Int = BuildConfig.VERSION_CODE

    @JavascriptInterface
    fun isRewardedAdReady(): Boolean = isRewardedReady()

    @JavascriptInterface
    fun showRewardedAd(rewardKey: String?) {
        val safeKey = rewardKey?.take(120)?.trim().orEmpty()
        mainHandler.post {
            onShowRewardedAd(safeKey)
        }
    }

    @JavascriptInterface
    fun setBannerVisible(visible: Boolean) {
        mainHandler.post {
            onBannerVisibilityRequest(visible)
        }
    }

    @JavascriptInterface
    fun setKeepScreenOn(enabled: Boolean) {
        mainHandler.post {
            if (enabled) {
                activity.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            } else {
                activity.window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }
    }

    @JavascriptInterface
    fun vibrate(durationMs: Long) {
        val clamped = durationMs.coerceIn(10L, 400L)
        mainHandler.post {
            try {
                val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val manager = activity.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                    manager?.defaultVibrator
                } else {
                    @Suppress("DEPRECATION")
                    activity.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator?.vibrate(
                        VibrationEffect.createOneShot(clamped, VibrationEffect.DEFAULT_AMPLITUDE)
                    )
                } else {
                    @Suppress("DEPRECATION")
                    vibrator?.vibrate(clamped)
                }
            } catch (_: Exception) {
                // Ignore vibration failures on devices without haptic hardware
            }
        }
    }

    @JavascriptInterface
    fun showNotification(title: String?, body: String?) {
        val safeTitle = title?.take(120)?.ifBlank { "StudyFlow" } ?: "StudyFlow"
        val safeBody = body?.take(300).orEmpty()
        mainHandler.post {
            try {
                ensureNotificationChannel()
                val launchIntent = Intent(activity, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
                val pendingIntent = PendingIntent.getActivity(
                    activity,
                    1001,
                    launchIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                val notification = NotificationCompat.Builder(
                    activity,
                    activity.getString(R.string.notif_channel_id)
                )
                    .setSmallIcon(R.drawable.ic_stat_studyflow)
                    .setContentTitle(safeTitle)
                    .setContentText(safeBody)
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setAutoCancel(true)
                    .setContentIntent(pendingIntent)
                    .build()

                NotificationManagerCompat.from(activity)
                    .notify((System.currentTimeMillis() and 0x7FFFFFFF).toInt(), notification)
            } catch (_: SecurityException) {
                // POST_NOTIFICATIONS permission not granted
            } catch (_: Exception) {
                // Ignore notification delivery issues safely
            }
        }
    }

    @JavascriptInterface
    fun shareText(text: String?) {
        val safeText = text?.take(2000)?.trim().orEmpty()
        if (safeText.isEmpty()) return
        mainHandler.post {
            try {
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, "StudyFlow")
                    putExtra(Intent.EXTRA_TEXT, safeText)
                }
                activity.startActivity(Intent.createChooser(intent, "Share StudyFlow"))
            } catch (_: Exception) {
                // Ignore share sheet failures safely
            }
        }
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val id = activity.getString(R.string.notif_channel_id)
            val manager = activity.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            if (manager?.getNotificationChannel(id) == null) {
                val channel = NotificationChannel(
                    id,
                    activity.getString(R.string.notif_channel_name),
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = activity.getString(R.string.notif_channel_desc)
                }
                manager?.createNotificationChannel(channel)
            }
        }
    }
}
