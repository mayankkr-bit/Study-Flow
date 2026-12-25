package com.mayank.studyflow

import android.app.Activity
import android.app.AppOpsManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Process
import android.provider.Settings
import android.text.TextUtils

/**
 * Live status snapshot of StudyFlow's 4 optional system permissions.
 */
data class StudyFlowPermissionStatus(
    val notifications: Boolean = false,
    val usageAccess: Boolean = false,
    val overlay: Boolean = false,
    val accessibility: Boolean = false
) {
    val enabledCount: Int
        get() = listOf(notifications, usageAccess, overlay, accessibility).count { it }
}

/**
 * Safe, crash-proof helpers to inspect and launch system settings pages for
 * Notifications, App Usage Access, Display Over Other Apps, and Accessibility Service.
 */
object PermissionsHelper {

    fun hasNotifications(context: Context): Boolean =
        runCatching { NotificationHelper.hasNotificationPermission(context) }.getOrDefault(false)

    fun hasUsageAccess(context: Context): Boolean {
        return try {
            val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager
                ?: return false
            val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                appOps.unsafeCheckOpNoThrow(
                    AppOpsManager.OPSTR_GET_USAGE_STATS,
                    Process.myUid(),
                    context.packageName
                )
            } else {
                @Suppress("DEPRECATION")
                appOps.checkOpNoThrow(
                    AppOpsManager.OPSTR_GET_USAGE_STATS,
                    Process.myUid(),
                    context.packageName
                )
            }
            mode == AppOpsManager.MODE_ALLOWED
        } catch (_: Throwable) {
            false
        }
    }

    fun hasOverlay(context: Context): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                Settings.canDrawOverlays(context)
            } else {
                true
            }
        } catch (_: Throwable) {
            false
        }
    }

    fun hasAccessibility(context: Context): Boolean {
        return try {
            val enabled = Settings.Secure.getInt(
                context.contentResolver,
                Settings.Secure.ACCESSIBILITY_ENABLED,
                0
            )
            if (enabled != 1) return false
            val services = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            ) ?: return false
            val splitter = TextUtils.SimpleStringSplitter(':')
            splitter.setString(services)
            val targetPrefix = "${context.packageName}/"
            while (splitter.hasNext()) {
                val entry = splitter.next()
                if (entry.startsWith(targetPrefix, ignoreCase = true)) {
                    return true
                }
            }
            false
        } catch (_: Throwable) {
            false
        }
    }

    fun snapshot(context: Context): StudyFlowPermissionStatus = StudyFlowPermissionStatus(
        notifications = hasNotifications(context),
        usageAccess = hasUsageAccess(context),
        overlay = hasOverlay(context),
        accessibility = hasAccessibility(context)
    )

    fun openNotificationSettings(context: Context) {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            }
        } else {
            appDetailsIntent(context)
        }
        launchSafely(context, intent)
    }

    fun openUsageAccessSettings(context: Context) {
        launchSafely(context, Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
    }

    fun openOverlaySettings(context: Context) {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:${context.packageName}")
            )
        } else {
            appDetailsIntent(context)
        }
        launchSafely(context, intent)
    }

    fun openAccessibilitySettings(context: Context) {
        launchSafely(context, Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
    }

    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                val pm = context.getSystemService(Context.POWER_SERVICE) as? android.os.PowerManager
                    ?: return true
                pm.isIgnoringBatteryOptimizations(context.packageName)
            } else {
                true
            }
        } catch (_: Throwable) {
            false
        }
    }

    fun openBatteryOptimizationSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
            val launched = runCatching {
                if (context !is Activity) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
            }.isSuccess
            if (!launched) {
                launchSafely(context, appDetailsIntent(context))
            }
        } else {
            launchSafely(context, appDetailsIntent(context))
        }
    }

    private fun appDetailsIntent(context: Context): Intent =
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
        }

    private fun launchSafely(context: Context, intent: Intent) {
        val launched = runCatching {
            if (context !is Activity) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }.isSuccess
        if (!launched) {
            runCatching {
                val fallback = appDetailsIntent(context)
                if (context !is Activity) fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(fallback)
            }
        }
    }
}
