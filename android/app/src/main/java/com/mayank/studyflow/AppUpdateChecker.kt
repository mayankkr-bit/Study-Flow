package com.mayank.studyflow

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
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
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.coroutines.resume

@Immutable
data class AvailableUpdate(
    val latestVersion: String,
    val currentVersion: String,
    val latestVersionCode: Int = 0,
    val releaseNotes: String? = null,
    val downloadUrl: String = AppUpdateChecker.PLAY_STORE_HTTPS_URL,
    val isPlayStoreUpdate: Boolean = false
)

sealed interface UpdateCheckResult {
    data class UpdateFound(val update: AvailableUpdate) : UpdateCheckResult
    data object PlayUpdateStarted : UpdateCheckResult
    data object UpToDate : UpdateCheckResult
    data object OfflineOrError : UpdateCheckResult
}

/**
 * Reliable dual-channel in-app update checker for StudyFlow:
 *  1. Google Play In-App Updates (`AppUpdateManagerFactory`) comparing integer `BuildConfig.VERSION_CODE`.
 *  2. Direct GitHub Pages manifest (`version.json`) on `Dispatchers.IO` with a 6s timeout,
 *     parsing `versionCode` as an `Int` first (NEVER lexicographical string comparison!).
 */
class AppUpdateChecker(private val context: Context) {

    private val appContext = context.applicationContext
    private var appUpdateManager: AppUpdateManager? = null
    private var installStateListener: InstallStateUpdatedListener? = null

    /**
     * Checks Google Play In-App Updates asynchronously using integer versionCode comparison.
     * Returns true if a native Play update flow was launched, otherwise false.
     */
    suspend fun tryPlayInAppUpdate(
        activity: Activity,
        launcher: ActivityResultLauncher<IntentSenderRequest>,
        onDownloaded: () -> Unit = {}
    ): UpdateCheckResult? = withTimeoutOrNull(PLAY_CHECK_TIMEOUT_MS) {
        suspendCancellableCoroutine { cont ->
            try {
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
                    val playCode = info.availableVersionCode()
                    val hasNewerPlay = info.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE &&
                        playCode > BuildConfig.VERSION_CODE
                    if (hasNewerPlay) {
                        val started = if (info.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE)) {
                            runCatching {
                                manager.startUpdateFlowForResult(
                                    info,
                                    launcher,
                                    AppUpdateOptions.newBuilder(AppUpdateType.FLEXIBLE).build()
                                )
                            }.getOrDefault(false)
                        } else if (info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE)) {
                            runCatching {
                                manager.startUpdateFlowForResult(
                                    info,
                                    launcher,
                                    AppUpdateOptions.newBuilder(AppUpdateType.IMMEDIATE).build()
                                )
                            }.getOrDefault(false)
                        } else {
                            false
                        }
                        if (cont.isActive) {
                            if (started) {
                                cont.resume(UpdateCheckResult.PlayUpdateStarted)
                            } else {
                                cont.resume(
                                    UpdateCheckResult.UpdateFound(
                                        AvailableUpdate(
                                            latestVersion = "code $playCode",
                                            currentVersion = BuildConfig.VERSION_NAME,
                                            latestVersionCode = playCode,
                                            downloadUrl = PLAY_STORE_HTTPS_URL,
                                            isPlayStoreUpdate = true
                                        )
                                    )
                                )
                            }
                        }
                    } else {
                        if (cont.isActive) cont.resume(null)
                    }
                }.addOnFailureListener {
                    // Expected on sideloaded / non-Play builds — fall back to remote manifest
                    if (cont.isActive) cont.resume(null)
                }
            } catch (_: Throwable) {
                if (cont.isActive) cont.resume(null)
            }
        }
    }

    /**
     * Legacy fire-and-forget wrapper kept for cold-launch compatibility.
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
                    info.availableVersionCode() > BuildConfig.VERSION_CODE &&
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
            }
        }
    }

    /** Resumes/completes a downloaded flexible Play update if one is waiting. */
    fun completeDownloadedPlayUpdate() {
        runCatching {
            appUpdateManager?.completeUpdate()
        }
    }

    /** Checks if a flexible Play update finished downloading while the app was backgrounded. */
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
     * Fetches `version.json` on `Dispatchers.IO` with a 6-second timeout.
     * Compares `versionCode` as an `Int` first (NEVER string comparison like "2.10" < "2.2").
     */
    suspend fun checkRemoteManifest(
        currentVersion: String = BuildConfig.VERSION_NAME,
        currentVersionCode: Int = BuildConfig.VERSION_CODE
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        var connection: HttpURLConnection? = null
        try {
            val url = URL(VERSION_MANIFEST_URL)
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = MANIFEST_TIMEOUT_MS
                readTimeout = MANIFEST_TIMEOUT_MS
                instanceFollowRedirects = true
                useCaches = false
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
            val remoteCode = json.optInt("versionCode", 0)
                .takeIf { it > 0 }
                ?: json.optString("versionCode").trim().toIntOrNull()
                ?: 0

            val latestRaw = json.optString("latestVersion")
                .ifBlank { json.optString("version") }
                .ifBlank { json.optString("versionName") }
                .trim()

            if (remoteCode <= 0 && latestRaw.isBlank()) {
                return@withContext UpdateCheckResult.OfflineOrError
            }

            val notes = json.optString("releaseNotes")
                .ifBlank { json.optString("notes") }
                .ifBlank { json.optString("changelog") }
                .trim()
                .takeIf { it.isNotEmpty() }

            val rawUrl = json.optString("playStoreUrl")
                .ifBlank { json.optString("downloadUrl") }
                .ifBlank { json.optString("itchUrl") }
                .ifBlank { json.optString("url") }
                .trim()
            val safeUrl = if (
                rawUrl.startsWith("https://", ignoreCase = true) ||
                rawUrl.startsWith("market://", ignoreCase = true)
            ) {
                rawUrl
            } else {
                PLAY_STORE_HTTPS_URL
            }

            val isNewer = if (remoteCode > 0) {
                remoteCode > currentVersionCode
            } else {
                isNewerVersion(latestRaw, currentVersion)
            }

            if (isNewer) {
                val cleanLatest = latestRaw.removePrefix("v").removePrefix("V")
                    .ifBlank { "build $remoteCode" }
                UpdateCheckResult.UpdateFound(
                    AvailableUpdate(
                        latestVersion = cleanLatest,
                        currentVersion = currentVersion.removePrefix("v").removePrefix("V"),
                        latestVersionCode = remoteCode,
                        releaseNotes = notes,
                        downloadUrl = safeUrl,
                        isPlayStoreUpdate = safeUrl.startsWith("market://") ||
                            safeUrl.contains("play.google.com", ignoreCase = true)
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
        const val PLAY_STORE_MARKET_URL = "market://details?id=com.mayank.studyflow"
        const val PLAY_STORE_HTTPS_URL = "https://play.google.com/store/apps/details?id=com.mayank.studyflow"
        const val DEFAULT_ITCH_URL = "https://mayankapp.itch.io/studyflow"
        private const val PLAY_CHECK_TIMEOUT_MS = 5_000L
        private const val MANIFEST_TIMEOUT_MS = 6_000

        /**
         * Opens Google Play (`market://`) first when updating from Play Store, falling back safely
         * to the HTTPS store link or manifest download URL.
         */
        fun openUpdateTarget(context: Context, update: AvailableUpdate): Boolean {
            val candidates = buildList {
                if (update.isPlayStoreUpdate) {
                    add(PLAY_STORE_MARKET_URL)
                    add(PLAY_STORE_HTTPS_URL)
                }
                if (update.downloadUrl.isNotBlank()) add(update.downloadUrl)
                add(PLAY_STORE_MARKET_URL)
                add(PLAY_STORE_HTTPS_URL)
                add(DEFAULT_ITCH_URL)
            }.distinct()
            for (target in candidates) {
                val ok = runCatching {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(target)).apply {
                        if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(intent)
                }.isSuccess
                if (ok) return true
            }
            return false
        }

        /**
         * Compares dotted numeric semantic versions ONLY (ignores leading "v" and suffixes).
         * Returns true strictly when [candidate] is numerically newer than [current].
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
