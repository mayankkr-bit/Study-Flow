package com.mayank.studyflow

import android.app.Activity
import android.content.Context
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import androidx.compose.runtime.Immutable
import com.google.android.play.core.appupdate.AppUpdateInfo
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.InstallStateUpdatedListener
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.install.model.UpdateAvailability
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

@Immutable
data class AvailableUpdate(
    val latestVersion: String,
    val currentVersion: String,
    val releaseNotes: String? = null,
    val downloadUrl: String = AppUpdateChecker.DEFAULT_ITCH_URL
)

sealed interface UpdateCheckResult {
    data class UpdateFound(val update: AvailableUpdate) : UpdateCheckResult
    data object PlayUpdateStarted : UpdateCheckResult
    data object UpToDate : UpdateCheckResult
    data object OfflineOrError : UpdateCheckResult
}

/**
 * Dual-channel in-app update checker for StudyFlow:
 *  1. Google Play In-App Updates (`AppUpdateType.FLEXIBLE`), safely caught on sideloaded APKs.
 *  2. Direct itch.io / GitHub Pages manifest check (`version.json`), silent on offline errors.
 */
class AppUpdateChecker(private val context: Context) {

    private val appContext = context.applicationContext
    private var appUpdateManager: AppUpdateManager? = null
    private var installStateListener: InstallStateUpdatedListener? = null

    /**
     * Checks Google Play for an available flexible update and starts the flow if allowed.
     * Fails silently on sideloaded APKs, emulators, or devices without Play Store.
     */
    fun checkPlayInAppUpdate(
        activity: Activity,
        launcher: ActivityResultLauncher<IntentSenderRequest>,
        onDownloaded: () -> Unit = {}
    ) {
        runCatching {
            val manager = appUpdateManager ?: AppUpdateManagerFactory.create(appContext).also {
                appUpdateManager = it
            }
            if (installStateListener == null) {
                val listener = InstallStateUpdatedListener { state ->
                    if (state.installStatus() == InstallStatus.DOWNLOADED) {
                        onDownloaded()
                    }
                }
                installStateListener = listener
                manager.registerListener(listener)
            }
            manager.appUpdateInfo.addOnSuccessListener { info: AppUpdateInfo ->
                if (info.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE &&
                    info.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE)
                ) {
                    runCatching {
                        manager.startUpdateFlowForResult(
                            info,
                            launcher,
                            AppUpdateOptions.newBuilder(AppUpdateType.FLEXIBLE).build()
                        )
                    }
                }
            }.addOnFailureListener {
                // Expected on sideloaded / non-Play installs — ignore silently
            }
        }
    }

    /**
     * Resumes/completes a downloaded flexible Play update if one is waiting.
     */
    fun completeDownloadedPlayUpdate() {
        runCatching {
            appUpdateManager?.completeUpdate()
        }
    }

    /**
     * Checks if a flexible Play update finished downloading while the app was backgrounded.
     */
    fun resumeIfDownloaded(onDownloaded: () -> Unit) {
        runCatching {
            val manager = appUpdateManager ?: return@runCatching
            manager.appUpdateInfo.addOnSuccessListener { info ->
                if (info.installStatus() == InstallStatus.DOWNLOADED) {
                    onDownloaded()
                }
            }
        }
    }

    fun release() {
        runCatching {
            val listener = installStateListener
            if (listener != null) {
                appUpdateManager?.unregisterListener(listener)
                installStateListener = null
            }
        }
    }

    /**
     * Fetches `version.json` on an IO thread with short timeouts.
     * Returns `UpdateFound` when `latestVersion > currentVersion`, otherwise `UpToDate` or `OfflineOrError`.
     */
    suspend fun checkRemoteManifest(
        currentVersion: String = BuildConfig.VERSION_NAME
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        var connection: HttpURLConnection? = null
        try {
            val url = URL(VERSION_MANIFEST_URL)
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                instanceFollowRedirects = true
                setRequestProperty("Accept", "application/json")
                setRequestProperty("Cache-Control", "no-cache")
            }
            val code = connection.responseCode
            if (code !in 200..299) {
                return@withContext UpdateCheckResult.OfflineOrError
            }
            val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            if (body.isBlank()) {
                return@withContext UpdateCheckResult.OfflineOrError
            }
            val json = JSONObject(body)
            val latestRaw = json.optString("latestVersion")
                .ifBlank { json.optString("version") }
                .ifBlank { json.optString("versionName") }
                .trim()
            if (latestRaw.isBlank()) {
                return@withContext UpdateCheckResult.OfflineOrError
            }
            val notes = json.optString("releaseNotes")
                .ifBlank { json.optString("notes") }
                .ifBlank { json.optString("changelog") }
                .trim()
                .takeIf { it.isNotEmpty() }
            val rawUrl = json.optString("itchUrl")
                .ifBlank { json.optString("downloadUrl") }
                .ifBlank { json.optString("url") }
                .trim()
            val safeUrl = if (rawUrl.startsWith("https://", ignoreCase = true)) rawUrl else DEFAULT_ITCH_URL

            if (isNewerVersion(latestRaw, currentVersion)) {
                UpdateCheckResult.UpdateFound(
                    AvailableUpdate(
                        latestVersion = latestRaw.removePrefix("v").removePrefix("V"),
                        currentVersion = currentVersion.removePrefix("v").removePrefix("V"),
                        releaseNotes = notes,
                        downloadUrl = safeUrl
                    )
                )
            } else {
                UpdateCheckResult.UpToDate
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            UpdateCheckResult.OfflineOrError
        } finally {
            runCatching { connection?.disconnect() }
        }
    }

    companion object {
        const val VERSION_MANIFEST_URL = "https://mayankkr-bit.github.io/Study-Flow/version.json"
        const val DEFAULT_ITCH_URL = "https://mayankapp.itch.io/studyflow"
        private const val CONNECT_TIMEOUT_MS = 5_000
        private const val READ_TIMEOUT_MS = 5_000

        /**
         * Compares dotted semantic version strings (ignoring leading "v" and pre-release suffixes).
         * Returns true strictly when [candidate] is newer than [current].
         */
        fun isNewerVersion(candidate: String, current: String): Boolean {
            val a = parseVersionParts(candidate)
            val b = parseVersionParts(current)
            if (a.isEmpty() || b.isEmpty()) return false
            val maxLen = maxOf(a.size, b.size)
            for (i in 0 until maxLen) {
                val ai = a.getOrElse(i) { 0 }
                val bi = b.getOrElse(i) { 0 }
                if (ai != bi) return ai > bi
            }
            return false
        }

        private fun parseVersionParts(raw: String): List<Int> {
            val cleaned = raw.trim()
                .removePrefix("v")
                .removePrefix("V")
                .substringBefore('-')
                .substringBefore('+')
                .trim()
            if (cleaned.isEmpty()) return emptyList()
            return cleaned.split('.').mapNotNull { part ->
                part.trim().toIntOrNull()
            }
        }
    }
}
