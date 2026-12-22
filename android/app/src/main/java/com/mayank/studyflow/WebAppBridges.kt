package com.mayank.studyflow

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.MediaStore
import android.util.Base64
import android.webkit.JavascriptInterface
import android.widget.Toast
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

private fun sanitizeFileName(raw: String, fallback: String, requiredExt: String): String {
    val base = raw.substringAfterLast('/').substringAfterLast('\\')
        .replace(Regex("[^A-Za-z0-9._-]"), "_")
        .trim('.')
    if (base.isBlank()) return fallback
    return if (base.lowercase().endsWith(requiredExt)) base else "$base$requiredExt"
}

private fun decodeBase64Payload(raw: String): ByteArray {
    val clean = raw.substringAfter("base64,", raw).replace("\n", "").replace("\r", "")
    return Base64.decode(clean, Base64.DEFAULT)
}

class AndroidRewardBridge(
    private val onShowRewarded: (String) -> Unit
) {
    private val mainHandler = Handler(Looper.getMainLooper())

    @JavascriptInterface
    fun showRewardedAd(rewardKey: String?) {
        val safeKey = rewardKey.orEmpty().trim()
        if (safeKey.isEmpty()) return
        mainHandler.post { onShowRewarded(safeKey) }
    }
}

class AndroidShareBridge(
    private val context: Context
) {
    private val mainHandler = Handler(Looper.getMainLooper())

    @JavascriptInterface
    fun shareImage(base64Data: String?, filename: String?) {
        if (base64Data.isNullOrBlank()) return
        val safeName = sanitizeFileName(filename.orEmpty(), "studyflow-week.png", ".png")
        Thread {
            try {
                val bytes = decodeBase64Payload(base64Data)
                if (bytes.isEmpty() || bytes.size > MAX_IMAGE_BYTES) return@Thread

                val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
                val file = File(reportsDir, safeName)
                FileOutputStream(file).use { it.write(bytes) }

                val uri: Uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    file
                )

                mainHandler.post {
                    try {
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "image/png"
                            putExtra(Intent.EXTRA_STREAM, uri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(
                            Intent.createChooser(shareIntent, "Share StudyFlow Report")
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    } catch (_: Exception) {
                        Toast.makeText(context, "Unable to open share sheet.", Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (_: Exception) {
                mainHandler.post {
                    Toast.makeText(context, "Could not prepare report image.", Toast.LENGTH_SHORT).show()
                }
            }
        }.start()
    }

    @JavascriptInterface
    fun saveImage(base64Data: String?, filename: String?) {
        if (base64Data.isNullOrBlank()) return
        val safeName = sanitizeFileName(filename.orEmpty(), "studyflow-week.png", ".png")
        Thread {
            try {
                val bytes = decodeBase64Payload(base64Data)
                if (bytes.isEmpty() || bytes.size > MAX_IMAGE_BYTES) return@Thread

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val values = ContentValues().apply {
                        put(MediaStore.Images.Media.DISPLAY_NAME, safeName)
                        put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                        put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/StudyFlow")
                        put(MediaStore.Images.Media.IS_PENDING, 1)
                    }
                    val resolver = context.contentResolver
                    val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    if (uri != null) {
                        resolver.openOutputStream(uri)?.use { it.write(bytes) }
                        values.clear()
                        values.put(MediaStore.Images.Media.IS_PENDING, 0)
                        resolver.update(uri, values, null, null)
                        return@Thread
                    }
                }

                // Fallback for API 24-28: save to app Pictures folder and share sheet if needed
                val dir = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES) ?: context.cacheDir
                val outDir = File(dir, "StudyFlow").apply { mkdirs() }
                val outFile = File(outDir, safeName)
                FileOutputStream(outFile).use { it.write(bytes) }
                mainHandler.post {
                    Toast.makeText(context, "Saved to Pictures/StudyFlow", Toast.LENGTH_SHORT).show()
                }
            } catch (_: Exception) {
                mainHandler.post {
                    Toast.makeText(context, "Could not save report image.", Toast.LENGTH_SHORT).show()
                }
            }
        }.start()
    }

    companion object {
        private const val MAX_IMAGE_BYTES = 16 * 1024 * 1024
    }
}

class AndroidBackupBridge(
    private val context: Context
) {
    private val mainHandler = Handler(Looper.getMainLooper())

    @JavascriptInterface
    fun exportJson(jsonContent: String?, filename: String?) {
        if (jsonContent.isNullOrBlank()) return
        val bytes = jsonContent.toByteArray(Charsets.UTF_8)
        if (bytes.size > MAX_BACKUP_BYTES) return
        val safeName = sanitizeFileName(filename.orEmpty(), "studyflow-backup.json", ".json")

        Thread {
            try {
                val backupsDir = File(context.cacheDir, "backups").apply { mkdirs() }
                val file = File(backupsDir, safeName)
                FileOutputStream(file).use { it.write(bytes) }

                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    file
                )

                mainHandler.post {
                    try {
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "application/json"
                            putExtra(Intent.EXTRA_STREAM, uri)
                            putExtra(Intent.EXTRA_SUBJECT, safeName)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(
                            Intent.createChooser(intent, "Save or Share StudyFlow Backup")
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    } catch (_: Exception) {
                        Toast.makeText(context, "Unable to export backup.", Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (_: Exception) {
                mainHandler.post {
                    Toast.makeText(context, "Backup export failed.", Toast.LENGTH_SHORT).show()
                }
            }
        }.start()
    }

    @JavascriptInterface
    fun copyText(text: String?) {
        val safe = text.orEmpty()
        mainHandler.post {
            try {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                cm?.setPrimaryClip(ClipData.newPlainText("StudyFlow", safe))
            } catch (_: Exception) {
            }
        }
    }

    companion object {
        private const val MAX_BACKUP_BYTES = 10 * 1024 * 1024
    }
}

class AndroidNotifyBridge(
    private val context: Context,
    private val onRequestPermission: () -> Unit
) {
    private val mainHandler = Handler(Looper.getMainLooper())

    @JavascriptInterface
    fun syncReminders(jsonArray: String?) {
        val payload = jsonArray.orEmpty().ifBlank { "[]" }
        mainHandler.post {
            NotificationHelper.syncReminders(context, payload)
        }
    }

    @JavascriptInterface
    fun showNotification(title: String?, body: String?, tag: String?) {
        mainHandler.post {
            NotificationHelper.showNotification(
                context = context,
                title = title.orEmpty().ifBlank { "StudyFlow" },
                body = body.orEmpty(),
                tag = tag.orEmpty(),
                channelId = StudyFlowApp.CHANNEL_ALERTS
            )
        }
    }

    @JavascriptInterface
    fun requestPermission() {
        mainHandler.post { onRequestPermission() }
    }

    @JavascriptInterface
    fun getPermissionStatus(): String {
        return if (NotificationHelper.hasNotificationPermission(context)) "granted" else "default"
    }

    @JavascriptInterface
    fun haptic() {
        mainHandler.post {
            try {
                val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                    vm?.defaultVibrator
                } else {
                    @Suppress("DEPRECATION")
                    context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                } ?: return@post

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createOneShot(18L, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(18L)
                }
            } catch (_: Exception) {
            }
        }
    }
}
