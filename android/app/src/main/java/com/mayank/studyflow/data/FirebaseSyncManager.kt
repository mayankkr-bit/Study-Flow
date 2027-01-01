package com.mayank.studyflow.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import androidx.compose.runtime.Immutable
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.GetCredentialUnsupportedException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.tasks.Task
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.PersistentCacheSettings
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.Source
import java.security.MessageDigest
import java.util.Locale
import java.util.Random
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

enum class CloudSyncStatus {
    IDLE,
    SYNCING,
    UP_TO_DATE,
    OFFLINE_QUEUED,
    ERROR
}

@Immutable
data class CloudAccountState(
    val isConfigured: Boolean = false,
    val isSignedIn: Boolean = false,
    val isBusy: Boolean = false,
    val uid: String? = null,
    val displayName: String? = null,
    val email: String? = null,
    val photoUrl: String? = null,
    val lastSyncedAtMs: Long = 0L,
    val syncStatus: CloudSyncStatus = CloudSyncStatus.IDLE,
    val statusMessage: String? = null
)

data class RemoteSyncPayload(
    val stateJson: String?,
    val proUnlocked: Boolean,
    val updatedAtMs: Long,
    val isFromCache: Boolean = false
)

data class RemoteProfilePayload(
    val displayName: String,
    val username: String,
    val gender: String,
    val studyTrack: String,
    val dailyGoalHours: Int? = null,
    val dailyGoalMinutes: Int? = null,
    val dailyTargetHours: Float? = null,
    val dailyTargetUpdatedAtMs: Long = 0L,
    val profileCompleted: Boolean,
    val updatedAtMs: Long,
    val proUnlocked: Boolean = false,
    val unlockedLooks: Set<String> = emptySet(),
    val unlockedPalettes: Set<String> = emptySet(),
    val unlockedAccents: Set<String> = emptySet(),
    val unlockedWallpapers: Set<String> = emptySet(),
    val unlockedClockStyles: Set<String> = emptySet(),
    val unlockedSounds: Set<String> = emptySet(),
    val unlockedChimes: Set<String> = emptySet(),
    val unlockedSkins: Set<String> = emptySet(),
    val unlockedBuddyDesigns: Set<String> = emptySet(),
    val unlockedPromoBadges: Set<String> = emptySet(),
    val xp: Int = 0,
    val coins: Int = 0,
    val streak: Int = 0,
    val bestStreak: Int = 0,
    val streakShields: Int? = null,
    val recoveryBalanceMinutes: Int = 0,
    val comebackBadgeEarnedCount: Int = 0,
    val theme: String? = null,
    val themeUpdatedAtMs: Long = 0L,
    val lookId: String? = null,
    val paletteId: String? = null,
    val accentId: String? = null,
    val wallpaperId: String? = null,
    val isFromCache: Boolean = false
)

@Immutable
data class RemoteAnnouncement(
    val id: String,
    val title: String,
    val message: String,
    val ctaText: String? = null,
    val actionRoute: String? = null
)

class LegacyGoogleSignInRequiredException(
    message: String,
    cause: Throwable? = null
) : IllegalStateException(message, cause)

/**
 * Pure Kotlin Firebase Auth (Credential Manager Google Sign-In) + offline-first Firestore sync manager.
 *
 * Gracefully degrades when `android/app/google-services.json` is not yet added:
 * - Reads `default_web_client_id` dynamically via `resources.getIdentifier(...)` so compilation
 *   always succeeds even without google-services.json.
 * - Guards all Firebase calls behind `FirebaseApp.getApps(context).isNotEmpty()`.
 *
 * Firestore document path: `users/{uid}/studyflow/state`
 */
class FirebaseSyncManager(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(SYNC_PREFS_NAME, Context.MODE_PRIVATE)

    private val _accountState = MutableStateFlow(readInitialAccountState())
    val accountState: StateFlow<CloudAccountState> = _accountState.asStateFlow()

    private val _isAuthReady = MutableStateFlow(false)
    val isAuthReady: StateFlow<Boolean> = _isAuthReady.asStateFlow()
    val isAuthResolved: StateFlow<Boolean> = isAuthReady

    @Volatile
    private var offlineCacheConfigured = false

    private var authStateListener: FirebaseAuth.AuthStateListener? = null

    init {
        attachAuthStateListenerSafely()
    }

    private fun attachAuthStateListenerSafely() {
        try {
            if (FirebaseApp.getApps(appContext).isEmpty()) {
                FirebaseApp.initializeApp(appContext)
            }
        } catch (_: Throwable) {
        }
        if (!hasFirebaseApp()) {
            _isAuthReady.value = true
            return
        }
        if (authStateListener != null) {
            _isAuthReady.value = true
            return
        }
        try {
            val listener = FirebaseAuth.AuthStateListener { auth ->
                val user = auth.currentUser
                if (user != null) {
                    setActiveAccountUid(user.uid)
                }
                refreshSessionState()
                _isAuthReady.value = true
            }
            authStateListener = listener
            FirebaseAuth.getInstance().addAuthStateListener(listener)
        } catch (_: Throwable) {
            authStateListener = null
            _isAuthReady.value = true
        }
    }

    fun release() {
        val listener = authStateListener ?: return
        authStateListener = null
        try {
            if (hasFirebaseApp()) {
                FirebaseAuth.getInstance().removeAuthStateListener(listener)
            }
        } catch (_: Throwable) {
        }
    }

    private fun hasFirebaseApp(): Boolean = try {
        FirebaseApp.getApps(appContext).isNotEmpty()
    } catch (_: Throwable) {
        false
    }

    private fun firestoreDb(): FirebaseFirestore? {
        if (!hasFirebaseApp()) return null
        return try {
            val db = FirebaseFirestore.getInstance()
            if (!offlineCacheConfigured) {
                offlineCacheConfigured = true
                try {
                    val settings = FirebaseFirestoreSettings.Builder()
                        .setLocalCacheSettings(PersistentCacheSettings.newBuilder().build())
                        .build()
                    db.firestoreSettings = settings
                } catch (_: Throwable) {
                    // Firestore may already have been started by StudyFlowApp
                }
            }
            db
        } catch (_: Throwable) {
            null
        }
    }

    fun currentUid(): String? = currentFirebaseUser()?.uid

    fun isOnline(): Boolean = try {
        val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val network = cm?.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    } catch (_: Throwable) {
        try {
            val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            val network = cm?.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } catch (_: Throwable) {
            false
        }
    }

    fun isPersistedSignedIn(): Boolean = try {
        prefs.getBoolean(KEY_IS_SIGNED_IN, false) ||
            currentUid() != null ||
            !getLastSignedInUid().isNullOrBlank()
    } catch (_: Throwable) {
        currentUid() != null
    }

    fun getLastSignedInUid(): String? = try {
        prefs.getString(KEY_LAST_SIGNED_IN_UID, null)?.takeIf { it.isNotBlank() }
    } catch (_: Throwable) {
        null
    }

    fun setActiveAccountUid(uid: String) {
        if (uid.isBlank()) return
        try {
            prefs.edit()
                .putBoolean(KEY_IS_SIGNED_IN, true)
                .putString(KEY_LAST_SIGNED_IN_UID, uid)
                .commit()
        } catch (_: Throwable) {
        }
    }

    fun markLocalMutationPending(uid: String, atMs: Long = System.currentTimeMillis()) {
        if (uid.isBlank()) return
        if (currentUid() != uid) return
        try {
            prefs.edit()
                .putString(KEY_DIRTY_UID, uid)
                .putLong(KEY_LAST_LOCAL_MUTATION_MS, atMs)
                .commit()
        } catch (_: Throwable) {
        }
    }

    fun hasPendingChangesFor(uid: String?): Boolean {
        if (uid.isNullOrBlank()) return false
        return try {
            prefs.getString(KEY_DIRTY_UID, null) == uid
        } catch (_: Throwable) {
            false
        }
    }

    fun clearPendingMutation(uid: String, pushedUpToMs: Long = Long.MAX_VALUE) {
        try {
            if (prefs.getString(KEY_DIRTY_UID, null) == uid && getLastLocalMutationMs() <= pushedUpToMs) {
                prefs.edit().remove(KEY_DIRTY_UID).commit()
            }
        } catch (_: Throwable) {
        }
    }

    fun getLastLocalMutationMs(): Long = try {
        prefs.getLong(KEY_LAST_LOCAL_MUTATION_MS, 0L)
    } catch (_: Throwable) {
        0L
    }

    fun setSyncStatus(status: CloudSyncStatus) {
        _accountState.update { state ->
            if (!state.isSignedIn) {
                state.copy(syncStatus = CloudSyncStatus.IDLE)
            } else {
                state.copy(syncStatus = status)
            }
        }
    }

    private fun syncedKeyFor(uid: String): String = "${KEY_LAST_SYNCED_PREFIX}${uid}"

    fun getLastSyncedAtMs(uid: String? = currentUid()): Long {
        if (uid.isNullOrBlank()) return 0L
        return try {
            prefs.getLong(syncedKeyFor(uid), 0L)
        } catch (_: Throwable) {
            try {
                prefs.edit().remove(syncedKeyFor(uid)).apply()
            } catch (_: Throwable) {
            }
            0L
        }
    }

    private fun saveLastSyncedAtMs(uid: String, timestampMs: Long) {
        if (uid.isBlank() || currentUid() != uid) return
        try {
            prefs.edit().putLong(syncedKeyFor(uid), timestampMs).commit()
        } catch (_: Throwable) {
        }
    }

    private fun readInitialAccountState(): CloudAccountState {
        val configured = isFirebaseConfigured()
        if (!configured) {
            return CloudAccountState(
                isConfigured = false,
                isSignedIn = false,
                lastSyncedAtMs = 0L,
                syncStatus = CloudSyncStatus.IDLE
            )
        }
        val user = currentFirebaseUser()
        val lastSynced = getLastSyncedAtMs(user?.uid)
        val initialStatus = when {
            user == null -> CloudSyncStatus.IDLE
            hasPendingChangesFor(user.uid) && !isOnline() -> CloudSyncStatus.OFFLINE_QUEUED
            lastSynced > 0L -> CloudSyncStatus.UP_TO_DATE
            else -> CloudSyncStatus.IDLE
        }
        return userToAccountState(
            user = user,
            isConfigured = true,
            lastSyncedAtMs = lastSynced,
            syncStatus = initialStatus
        )
    }

    private fun currentFirebaseUser(): FirebaseUser? {
        if (!hasFirebaseApp()) return null
        return try {
            FirebaseAuth.getInstance().currentUser
        } catch (_: Throwable) {
            null
        }
    }

    private fun userToAccountState(
        user: FirebaseUser?,
        isConfigured: Boolean,
        lastSyncedAtMs: Long,
        isBusy: Boolean = false,
        syncStatus: CloudSyncStatus = if (user == null) CloudSyncStatus.IDLE else if (lastSyncedAtMs > 0L) CloudSyncStatus.UP_TO_DATE else CloudSyncStatus.IDLE,
        statusMessage: String? = null
    ): CloudAccountState = CloudAccountState(
        isConfigured = isConfigured,
        isSignedIn = user != null,
        isBusy = isBusy,
        uid = user?.uid,
        displayName = user?.displayName?.takeIf { it.isNotBlank() } ?: user?.email?.substringBefore("@"),
        email = user?.email,
        photoUrl = user?.photoUrl?.toString(),
        lastSyncedAtMs = lastSyncedAtMs,
        syncStatus = syncStatus,
        statusMessage = statusMessage
    )

    private fun isFirebaseConfigured(): Boolean = hasFirebaseApp()

    private fun getWebClientId(): String {
        return try {
            val resId = appContext.resources.getIdentifier(
                "default_web_client_id",
                "string",
                appContext.packageName
            )
            val fromRes = if (resId != 0) appContext.getString(resId).trim() else ""
            if (fromRes.isNotBlank() && !fromRes.startsWith("YOUR_")) {
                fromRes
            } else {
                DEFAULT_WEB_CLIENT_ID
            }
        } catch (_: Throwable) {
            DEFAULT_WEB_CLIENT_ID
        }
    }

    /**
     * Builds the legacy GoogleSignInClient intent used as automatic fallback when Credential Manager
     * throws NoCredentialException, GetCredentialUnsupportedException, or fails on OEM ROMs (e.g., Vivo/Funtouch).
     */
    @Suppress("DEPRECATION")
    fun getLegacyGoogleSignInIntent(activityContext: Context): Intent {
        val webClientId = getWebClientId()
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken(webClientId)
            .requestEmail()
            .requestProfile()
            .build()
        val client = GoogleSignIn.getClient(activityContext, gso)
        return client.signInIntent
    }

    fun refreshSessionState() {
        val configured = isFirebaseConfigured()
        if (!configured) {
            _accountState.update {
                it.copy(
                    isConfigured = false,
                    isSignedIn = false,
                    isBusy = false,
                    uid = null,
                    lastSyncedAtMs = 0L,
                    syncStatus = CloudSyncStatus.IDLE
                )
            }
            return
        }
        val user = currentFirebaseUser()
        val lastSynced = getLastSyncedAtMs(user?.uid)
        _accountState.update { prev ->
            val keepStatus = if (user != null && prev.uid == user.uid && prev.syncStatus != CloudSyncStatus.IDLE) {
                prev.syncStatus
            } else if (user == null) {
                CloudSyncStatus.IDLE
            } else if (hasPendingChangesFor(user.uid) && !isOnline()) {
                CloudSyncStatus.OFFLINE_QUEUED
            } else if (lastSynced > 0L) {
                CloudSyncStatus.UP_TO_DATE
            } else {
                CloudSyncStatus.IDLE
            }
            val next = userToAccountState(
                user = user,
                isConfigured = true,
                lastSyncedAtMs = lastSynced,
                isBusy = prev.isBusy && prev.uid == user?.uid,
                syncStatus = keepStatus,
                statusMessage = if (prev.uid == user?.uid) prev.statusMessage else null
            )
            if (next == prev) prev else next
        }
    }

    @Suppress("DEPRECATION")
    private fun getSigningSha1Fingerprint(): String? {
        return try {
            val packageInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                appContext.packageManager.getPackageInfo(
                    appContext.packageName,
                    PackageManager.GET_SIGNING_CERTIFICATES
                )
            } else {
                appContext.packageManager.getPackageInfo(
                    appContext.packageName,
                    PackageManager.GET_SIGNATURES
                )
            }
            val certBytes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val info = packageInfo.signingInfo
                if (info == null) {
                    null
                } else if (info.hasMultipleSigners()) {
                    info.apkContentsSigners.firstOrNull()?.toByteArray()
                } else {
                    info.signingCertificateHistory.firstOrNull()?.toByteArray()
                }
            } else {
                packageInfo.signatures?.firstOrNull()?.toByteArray()
            } ?: return null
            val digest = MessageDigest.getInstance("SHA-1").digest(certBytes)
            digest.joinToString(":") { "%02X".format(Locale.ROOT, it) }
        } catch (_: Throwable) {
            null
        }
    }

    private fun withSha1Hint(message: String): String {
        val sha1 = getSigningSha1Fingerprint()
        return if (!sha1.isNullOrBlank()) "$message (APK SHA-1: $sha1)" else message
    }

    fun formatGoogleSignInError(error: Throwable): String {
        if (error is ApiException) {
            val code = error.statusCode
            val detail = when (code) {
                10 -> "Developer configuration mismatch (SHA-1/OAuth client)."
                7 -> "Network error. Check your internet connection."
                12500 -> "Google Play Services sign-in error. Update Play Services or use Email."
                12501 -> "Google Sign-In was cancelled."
                12502 -> "Sign-in already in progress. Please wait."
                else -> error.localizedMessage?.takeIf { it.isNotBlank() } ?: "Unexpected Google error."
            }
            val base = "Google Sign-In failed (code $code): $detail"
            return if (code == 10 || code == 12500) withSha1Hint(base) else base
        }
        val raw = error.localizedMessage.orEmpty()
        val lower = raw.lowercase(Locale.ROOT)
        return when {
            error is GetCredentialCancellationException -> "Google Sign-In was cancelled."
            error is NoCredentialException -> "No Google account found on this device. Add one in Android Settings and try again."
            error is GetCredentialUnsupportedException -> "Credential Manager is unavailable on this device. Switching to legacy Google Sign-In."
            error is GoogleIdTokenParsingException -> "Could not read Google account token. Please try again."
            lower.contains("developer_error") || lower.contains("10:") || lower.contains("sha-1") || lower.contains("sha1") || lower.contains("reauth") ->
                withSha1Hint("Google Sign-In failed (code 10): Configuration mismatch (SHA-1). Please update the app or try Email Sign-In.")
            lower.contains("network") || lower.contains("unreachable") || lower.contains("timeout") || lower.contains("unable to resolve") ->
                "Google Sign-In failed: No internet connection. Check your network and try again."
            error is FirebaseAuthException ->
                "Google Sign-In failed (${error.errorCode}): ${error.localizedMessage?.takeIf { it.isNotBlank() } ?: "Authentication failed."}"
            raw.isNotBlank() -> "Google Sign-In failed: $raw"
            else -> "Google Sign-In failed. Please try again."
        }
    }

    /** Reports a Google Sign-In error message cleanly to CloudAccountState. */
    fun reportAuthError(message: String) {
        _accountState.update { it.copy(isBusy = false, statusMessage = message) }
    }

    /** Clears transient busy flag when legacy Google Sign-In is cancelled. */
    fun clearAuthBusy(message: String? = null) {
        _accountState.update { it.copy(isBusy = false, statusMessage = message) }
    }

    /** Exchanges a Google ID token (from either Credential Manager or legacy GoogleSignInClient) with Firebase Auth. */
    suspend fun signInWithGoogleIdToken(googleIdToken: String): Result<FirebaseUser> {
        if (!hasFirebaseApp()) {
            val msg = UNAVAILABLE_MESSAGE
            _accountState.update { it.copy(isConfigured = false, isBusy = false, statusMessage = msg) }
            return Result.failure(IllegalStateException(msg))
        }
        if (googleIdToken.isBlank()) {
            val msg = "Google Sign-In failed: Received an empty Google ID token."
            _accountState.update { it.copy(isBusy = false, statusMessage = msg) }
            return Result.failure(IllegalStateException(msg))
        }
        _accountState.update { it.copy(isBusy = true, statusMessage = null) }
        return try {
            val firebaseCredential = GoogleAuthProvider.getCredential(googleIdToken, null)
            val authResult = withContext(Dispatchers.IO) {
                FirebaseAuth.getInstance().signInWithCredential(firebaseCredential).awaitTask()
            }
            val user = authResult.user ?: throw IllegalStateException("Google Sign-In returned no user.")
            setActiveAccountUid(user.uid)
            val lastSynced = getLastSyncedAtMs(user.uid)
            resetSocialPresenceCache()
            _accountState.value = userToAccountState(
                user = user,
                isConfigured = true,
                lastSyncedAtMs = lastSynced,
                isBusy = false,
                syncStatus = CloudSyncStatus.SYNCING,
                statusMessage = "Signed in as ${user.displayName ?: user.email ?: "StudyFlow user"}"
            )
            Result.success(user)
        } catch (e: Throwable) {
            val msg = formatGoogleSignInError(e)
            _accountState.update { it.copy(isBusy = false, statusMessage = msg) }
            Result.failure(IllegalStateException(msg, e))
        }
    }

    /**
     * Launches Android Credential Manager Google Sign-In using GetGoogleIdOption (non-filtered, non-autoselect)
     * and GetSignInWithGoogleOption. If Credential Manager throws NoCredentialException,
     * GetCredentialUnsupportedException, or fails unexpectedly, returns LegacyGoogleSignInRequiredException
     * so MainActivity immediately launches the legacy GoogleSignInClient fallback.
     * Note: Must receive an Activity Context (not Application Context).
     */
    suspend fun signInWithGoogle(activityContext: Context): Result<FirebaseUser> {
        if (!hasFirebaseApp()) {
            val msg = UNAVAILABLE_MESSAGE
            _accountState.update { it.copy(isConfigured = false, isBusy = false, statusMessage = msg) }
            return Result.failure(IllegalStateException(msg))
        }
        val webClientId = getWebClientId()
        _accountState.update { it.copy(isBusy = true, statusMessage = null) }

        return try {
            val credentialManager = CredentialManager.create(activityContext)
            val googleIdOption = GetGoogleIdOption.Builder()
                .setServerClientId(webClientId)
                .setFilterByAuthorizedAccounts(false)
                .setAutoSelectEnabled(false)
                .build()
            val signInWithGoogleOption = GetSignInWithGoogleOption.Builder(webClientId)
                .build()

            val response = try {
                val primaryRequest = GetCredentialRequest.Builder()
                    .addCredentialOption(signInWithGoogleOption)
                    .build()
                credentialManager.getCredential(
                    request = primaryRequest,
                    context = activityContext
                )
            } catch (cancel: GetCredentialCancellationException) {
                throw cancel
            } catch (primaryErr: GetCredentialException) {
                try {
                    val fallbackRequest = GetCredentialRequest.Builder()
                        .addCredentialOption(googleIdOption)
                        .build()
                    credentialManager.getCredential(
                        request = fallbackRequest,
                        context = activityContext
                    )
                } catch (_: GetCredentialException) {
                    throw LegacyGoogleSignInRequiredException(
                        formatGoogleSignInError(primaryErr),
                        primaryErr
                    )
                }
            }

            val credential = response.credential
            if (credential !is CustomCredential ||
                credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                throw LegacyGoogleSignInRequiredException("Unexpected Google credential type received.")
            }

            val googleIdToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
            signInWithGoogleIdToken(googleIdToken)
        } catch (cancel: GetCredentialCancellationException) {
            val msg = formatGoogleSignInError(cancel)
            _accountState.update { it.copy(isBusy = false, statusMessage = msg) }
            Result.failure(CancellationException(msg))
        } catch (e: NoCredentialException) {
            Result.failure(LegacyGoogleSignInRequiredException(formatGoogleSignInError(e), e))
        } catch (e: GetCredentialUnsupportedException) {
            Result.failure(LegacyGoogleSignInRequiredException(formatGoogleSignInError(e), e))
        } catch (e: LegacyGoogleSignInRequiredException) {
            Result.failure(e)
        } catch (e: GetCredentialException) {
            Result.failure(LegacyGoogleSignInRequiredException(formatGoogleSignInError(e), e))
        } catch (e: Throwable) {
            Result.failure(LegacyGoogleSignInRequiredException(formatGoogleSignInError(e), e))
        }
    }

    /** Signs in an existing user via Firebase Email & Password authentication. */
    suspend fun signInWithEmail(email: String, password: String): Result<FirebaseUser> {
        if (!hasFirebaseApp()) {
            _accountState.update { it.copy(isBusy = false, statusMessage = UNAVAILABLE_MESSAGE) }
            return Result.failure(IllegalStateException(UNAVAILABLE_MESSAGE))
        }
        val cleanEmail = email.trim()
        if (cleanEmail.isEmpty() || !cleanEmail.contains("@")) {
            val msg = "Please enter a valid email address."
            _accountState.update { it.copy(isBusy = false, statusMessage = msg) }
            return Result.failure(IllegalArgumentException(msg))
        }
        if (password.length < 6) {
            val msg = "Password must be at least 6 characters."
            _accountState.update { it.copy(isBusy = false, statusMessage = msg) }
            return Result.failure(IllegalArgumentException(msg))
        }
        _accountState.update { it.copy(isBusy = true, statusMessage = null) }
        return try {
            val res = withContext(Dispatchers.IO) {
                FirebaseAuth.getInstance().signInWithEmailAndPassword(cleanEmail, password).awaitTask()
            }
            val user = res.user ?: throw IllegalStateException(UNAVAILABLE_MESSAGE)
            setActiveAccountUid(user.uid)
            resetSocialPresenceCache()
            _accountState.value = userToAccountState(
                user = user,
                isConfigured = true,
                lastSyncedAtMs = getLastSyncedAtMs(user.uid),
                isBusy = false,
                syncStatus = CloudSyncStatus.SYNCING,
                statusMessage = "Signed in as ${user.displayName ?: user.email ?: "StudyFlow user"}"
            )
            Result.success(user)
        } catch (_: FirebaseAuthInvalidUserException) {
            val msg = "No account found for this email. Try Create Account."
            _accountState.update { it.copy(isBusy = false, statusMessage = msg) }
            Result.failure(IllegalStateException(msg))
        } catch (_: FirebaseAuthInvalidCredentialsException) {
            val msg = "Incorrect email or password. Please try again."
            _accountState.update { it.copy(isBusy = false, statusMessage = msg) }
            Result.failure(IllegalStateException(msg))
        } catch (e: Throwable) {
            val msg = e.localizedMessage?.takeIf { it.isNotBlank() } ?: UNAVAILABLE_MESSAGE
            _accountState.update { it.copy(isBusy = false, statusMessage = msg) }
            Result.failure(e)
        }
    }

    /** Creates a new Firebase Email & Password account and stores the user's display name. */
    suspend fun createAccountWithEmail(name: String, email: String, password: String): Result<FirebaseUser> {
        if (!hasFirebaseApp()) {
            _accountState.update { it.copy(isBusy = false, statusMessage = UNAVAILABLE_MESSAGE) }
            return Result.failure(IllegalStateException(UNAVAILABLE_MESSAGE))
        }
        val cleanName = name.trim().take(48)
        val cleanEmail = email.trim()
        if (cleanName.isEmpty()) {
            val msg = "Please enter your name."
            _accountState.update { it.copy(isBusy = false, statusMessage = msg) }
            return Result.failure(IllegalArgumentException(msg))
        }
        if (cleanEmail.isEmpty() || !cleanEmail.contains("@")) {
            val msg = "Please enter a valid email address."
            _accountState.update { it.copy(isBusy = false, statusMessage = msg) }
            return Result.failure(IllegalArgumentException(msg))
        }
        if (password.length < 6) {
            val msg = "Password must be at least 6 characters."
            _accountState.update { it.copy(isBusy = false, statusMessage = msg) }
            return Result.failure(IllegalArgumentException(msg))
        }
        _accountState.update { it.copy(isBusy = true, statusMessage = null) }
        return try {
            val res = withContext(Dispatchers.IO) {
                FirebaseAuth.getInstance().createUserWithEmailAndPassword(cleanEmail, password).awaitTask()
            }
            val user = res.user ?: throw IllegalStateException(UNAVAILABLE_MESSAGE)
            setActiveAccountUid(user.uid)
            runCatching {
                val profileUpdate = UserProfileChangeRequest.Builder()
                    .setDisplayName(cleanName)
                    .build()
                withContext(Dispatchers.IO) {
                    user.updateProfile(profileUpdate).awaitTask()
                }
            }
            resetSocialPresenceCache()
            _accountState.value = userToAccountState(
                user = user,
                isConfigured = true,
                lastSyncedAtMs = 0L,
                isBusy = false,
                syncStatus = CloudSyncStatus.SYNCING,
                statusMessage = "Welcome, $cleanName"
            )
            Result.success(user)
        } catch (_: FirebaseAuthUserCollisionException) {
            val msg = "An account with this email already exists. Try Sign In."
            _accountState.update { it.copy(isBusy = false, statusMessage = msg) }
            Result.failure(IllegalStateException(msg))
        } catch (_: FirebaseAuthWeakPasswordException) {
            val msg = "Choose a stronger password (at least 6 characters)."
            _accountState.update { it.copy(isBusy = false, statusMessage = msg) }
            Result.failure(IllegalStateException(msg))
        } catch (e: Throwable) {
            val msg = e.localizedMessage?.takeIf { it.isNotBlank() } ?: UNAVAILABLE_MESSAGE
            _accountState.update { it.copy(isBusy = false, statusMessage = msg) }
            Result.failure(e)
        }
    }

    /** Sends a Firebase password reset email. */
    suspend fun sendPasswordReset(email: String): Result<Unit> {
        if (!hasFirebaseApp()) {
            _accountState.update { it.copy(isBusy = false, statusMessage = UNAVAILABLE_MESSAGE) }
            return Result.failure(IllegalStateException(UNAVAILABLE_MESSAGE))
        }
        val cleanEmail = email.trim()
        if (cleanEmail.isEmpty() || !cleanEmail.contains("@")) {
            val msg = "Enter your email above to receive a reset link."
            _accountState.update { it.copy(isBusy = false, statusMessage = msg) }
            return Result.failure(IllegalArgumentException(msg))
        }
        _accountState.update { it.copy(isBusy = true, statusMessage = null) }
        val result: Result<Unit> = suspendCancellableCoroutine { cont ->
            try {
                FirebaseAuth.getInstance()
                    .sendPasswordResetEmail(cleanEmail)
                    .addOnSuccessListener {
                        if (cont.isActive) cont.resume(Result.success(Unit))
                    }
                    .addOnFailureListener { exc ->
                        if (cont.isActive) cont.resume(Result.failure(exc))
                    }
            } catch (t: Throwable) {
                if (cont.isActive) cont.resume(Result.failure(t))
            }
        }
        return if (result.isSuccess) {
            val msg = "Reset link sent! Check your Inbox and Spam folder. (If you signed up with Google, use Continue with Google.)"
            _accountState.update { it.copy(isBusy = false, statusMessage = msg) }
            Result.success(Unit)
        } else {
            val err = result.exceptionOrNull()
            val msg = when (err) {
                is FirebaseAuthInvalidUserException -> "No account found for this email."
                is FirebaseAuthInvalidCredentialsException -> "Please enter a valid email address."
                else -> err?.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: "Could not send reset link right now."
            }
            _accountState.update { it.copy(isBusy = false, statusMessage = msg) }
            Result.failure(err ?: IllegalStateException(msg))
        }
    }

    suspend fun signOut() {
        if (hasFirebaseApp()) {
            try {
                FirebaseAuth.getInstance().signOut()
            } catch (_: Throwable) {
            }
        }
        try {
            CredentialManager.create(appContext).clearCredentialState(ClearCredentialStateRequest())
        } catch (_: Throwable) {
        }
        @Suppress("DEPRECATION")
        runCatching {
            val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestEmail()
                .build()
            GoogleSignIn.getClient(appContext, gso).signOut()
        }
        try {
            prefs.edit().clear().commit()
        } catch (_: Throwable) {
        }
        resetSocialPresenceCache()
        val configured = isFirebaseConfigured()
        _accountState.value = CloudAccountState(
            isConfigured = configured,
            isSignedIn = false,
            isBusy = false,
            uid = null,
            displayName = null,
            email = null,
            photoUrl = null,
            lastSyncedAtMs = 0L,
            syncStatus = CloudSyncStatus.IDLE,
            statusMessage = "Signed out"
        )
    }

    /**
     * Pushes the full local state JSON snapshot strictly to `users/{uid}/studyflow/state`.
     * When offline, enqueues the write in Firestore's persistent offline cache without hanging.
     * Never writes guest data or another account's snapshot across UID boundaries.
     */
    suspend fun pushState(
        rawStateJson: String,
        proUnlocked: Boolean,
        silent: Boolean = false,
        expectedUid: String? = null,
        pushedMutationMs: Long = getLastLocalMutationMs()
    ): Result<Long> {
        if (!isFirebaseConfigured()) {
            return Result.failure(IllegalStateException(UNAVAILABLE_MESSAGE))
        }
        val user = currentFirebaseUser()
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val targetUid = user.uid
        if (expectedUid != null && targetUid != expectedUid) {
            return Result.failure(CancellationException("Account changed before cloud upload."))
        }
        val db = firestoreDb()
            ?: return Result.failure(IllegalStateException(UNAVAILABLE_MESSAGE))

        val nowMs = System.currentTimeMillis()
        val userDocRef = db.collection("users").document(targetUid)
        val docRef = userDocRef.collection("studyflow").document("state")

        val payload = hashMapOf<String, Any>(
            "stateJson" to rawStateJson,
            "proUnlocked" to proUnlocked,
            "updatedAtMs" to nowMs,
            "platform" to "android",
            "email" to (user.email ?: "")
        )
        val summaryPayload = extractPermanentSummaryFromJson(rawStateJson, proUnlocked, nowMs)

        // When offline, enqueue into Firestore's persistent cache without blocking on server ack.
        if (!isOnline()) {
            markLocalMutationPending(targetUid, maxOf(nowMs, getLastLocalMutationMs()))
            try {
                val batch = db.batch()
                batch.set(docRef, payload, SetOptions.merge())
                if (summaryPayload.isNotEmpty()) {
                    batch.set(userDocRef, summaryPayload, SetOptions.merge())
                }
                batch.commit()
            } catch (_: Throwable) {
            }
            if (currentUid() == targetUid) {
                _accountState.update {
                    it.copy(
                        isBusy = false,
                        syncStatus = CloudSyncStatus.OFFLINE_QUEUED
                    )
                }
            }
            return Result.success(nowMs)
        }

        _accountState.update {
            if (it.uid == targetUid) {
                it.copy(
                    isBusy = if (silent) it.isBusy else true,
                    syncStatus = CloudSyncStatus.SYNCING,
                    statusMessage = if (silent) it.statusMessage else null
                )
            } else it
        }

        return try {
            withContext(Dispatchers.IO) {
                val batch = db.batch()
                batch.set(docRef, payload, SetOptions.merge())
                if (summaryPayload.isNotEmpty()) {
                    batch.set(userDocRef, summaryPayload, SetOptions.merge())
                }
                batch.commit().awaitTask()
            }
            if (currentUid() != targetUid) {
                return Result.failure(CancellationException("Account changed during cloud upload."))
            }

            saveLastSyncedAtMs(targetUid, nowMs)
            clearPendingMutation(targetUid, pushedMutationMs)
            _accountState.update {
                if (it.uid == targetUid) {
                    it.copy(
                        isBusy = false,
                        lastSyncedAtMs = nowMs,
                        syncStatus = CloudSyncStatus.UP_TO_DATE,
                        statusMessage = if (silent) it.statusMessage else "Cloud backup complete"
                    )
                } else it
            }
            Result.success(nowMs)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            val offlineNow = !isOnline()
            val msg = e.localizedMessage?.takeIf { it.isNotBlank() } ?: "Cloud sync failed"
            if (currentUid() == targetUid) {
                _accountState.update {
                    if (it.uid == targetUid) {
                        it.copy(
                            isBusy = false,
                            syncStatus = if (offlineNow) CloudSyncStatus.OFFLINE_QUEUED else CloudSyncStatus.ERROR,
                            statusMessage = if (silent) it.statusMessage else msg
                        )
                    } else it
                }
            }
            Result.failure(e)
        }
    }

    /**
     * Pulls the cloud snapshot strictly from `users/{uid}/studyflow/state`.
     * Tries `Source.SERVER` first when online and gracefully falls back to `Source.CACHE`
     * if the server request fails (e.g., flaky Wi-Fi or captive portal).
     */
    suspend fun pullState(
        expectedUid: String? = null,
        silent: Boolean = false
    ): Result<RemoteSyncPayload?> {
        if (!isFirebaseConfigured()) {
            return Result.failure(IllegalStateException(UNAVAILABLE_MESSAGE))
        }
        val user = currentFirebaseUser()
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val targetUid = user.uid
        if (expectedUid != null && targetUid != expectedUid) {
            return Result.failure(CancellationException("Account changed before cloud pull."))
        }
        val db = firestoreDb()
            ?: return Result.failure(IllegalStateException(UNAVAILABLE_MESSAGE))

        if (!silent) {
            _accountState.update {
                if (it.uid == targetUid) {
                    it.copy(
                        isBusy = true,
                        syncStatus = CloudSyncStatus.SYNCING,
                        statusMessage = null
                    )
                } else it
            }
        }

        return try {
            val docRef = db
                .collection("users")
                .document(targetUid)
                .collection("studyflow")
                .document("state")

            val snapshot = withContext(Dispatchers.IO) {
                try {
                    docRef.get(Source.SERVER).awaitTask()
                } catch (_: Throwable) {
                    docRef.get(Source.CACHE).awaitTask()
                }
            }
            if (currentUid() != targetUid) {
                return Result.failure(CancellationException("Account changed during cloud pull."))
            }

            val fromCache = snapshot.metadata.isFromCache
            if (!snapshot.exists()) {
                if (fromCache) {
                    // Never mistake an empty offline cache for a confirmed non-existent server document.
                    return Result.failure(IllegalStateException("Server state unavailable; keeping local data."))
                }
                _accountState.update {
                    if (it.uid == targetUid) {
                        it.copy(
                            isBusy = if (silent) it.isBusy else false,
                            syncStatus = CloudSyncStatus.UP_TO_DATE
                        )
                    } else it
                }
                return Result.success(null)
            }

            val remoteJson = snapshot.getString("stateJson")
            val remotePro = snapshot.getBoolean("proUnlocked") ?: false
            val updatedAtMs = snapshot.getLong("updatedAtMs") ?: 0L
            if (!fromCache && updatedAtMs > 0L) {
                saveLastSyncedAtMs(targetUid, updatedAtMs)
            }
            _accountState.update {
                if (it.uid == targetUid) {
                    it.copy(
                        isBusy = if (silent) it.isBusy else false,
                        lastSyncedAtMs = if (updatedAtMs > 0L) updatedAtMs else it.lastSyncedAtMs,
                        syncStatus = if (fromCache && !isOnline()) CloudSyncStatus.OFFLINE_QUEUED else CloudSyncStatus.UP_TO_DATE
                    )
                } else it
            }
            Result.success(
                RemoteSyncPayload(
                    stateJson = remoteJson,
                    proUnlocked = remotePro,
                    updatedAtMs = updatedAtMs,
                    isFromCache = fromCache
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            val offlineNow = !isOnline()
            if (currentUid() == targetUid) {
                _accountState.update {
                    if (it.uid == targetUid) {
                        it.copy(
                            isBusy = if (silent) it.isBusy else false,
                            syncStatus = if (offlineNow) CloudSyncStatus.OFFLINE_QUEUED else CloudSyncStatus.ERROR
                        )
                    } else it
                }
            }
            Result.failure(e)
        }
    }

    /**
     * Fetches the user's cloud profile and permanent entitlements by merging both
     * `users/{uid}` and `users/{uid}/studyflow/profile`.
     * Properly returns `Result.failure` when reads fail so callers never mistake a network error
     * for a missing cloud document.
     */
    suspend fun pullProfile(expectedUid: String? = null): Result<RemoteProfilePayload?> {
        if (!isFirebaseConfigured()) {
            return Result.failure(IllegalStateException(UNAVAILABLE_MESSAGE))
        }
        val user = currentFirebaseUser()
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val targetUid = user.uid
        if (expectedUid != null && targetUid != expectedUid) {
            return Result.failure(CancellationException("Account changed before profile pull."))
        }
        val db = firestoreDb()
            ?: return Result.failure(IllegalStateException(UNAVAILABLE_MESSAGE))

        return try {
            val userRef = db.collection("users").document(targetUid)
            val primaryRef = userRef.collection("studyflow").document("profile")
            val (uRes, pRes) = withContext(Dispatchers.IO) {
                val uAttempt = runCatching {
                    try {
                        userRef.get(Source.SERVER).awaitTask()
                    } catch (_: Throwable) {
                        userRef.get(Source.CACHE).awaitTask()
                    }
                }
                val pAttempt = runCatching {
                    try {
                        primaryRef.get(Source.SERVER).awaitTask()
                    } catch (_: Throwable) {
                        primaryRef.get(Source.CACHE).awaitTask()
                    }
                }
                uAttempt to pAttempt
            }
            if (currentUid() != targetUid) {
                return Result.failure(CancellationException("Account changed during profile pull."))
            }
            if (uRes.isFailure && pRes.isFailure) {
                return Result.failure(
                    uRes.exceptionOrNull()
                        ?: pRes.exceptionOrNull()
                        ?: IllegalStateException("Could not load cloud profile.")
                )
            }
            val userSnap = uRes.getOrNull()
            val primarySnap = pRes.getOrNull()
            val hasUser = userSnap != null && userSnap.exists()
            val hasPrimary = primarySnap != null && primarySnap.exists()
            val profileFromCache = (userSnap?.metadata?.isFromCache == true) || (primarySnap?.metadata?.isFromCache == true)
            if (!hasUser && !hasPrimary) {
                if (uRes.isFailure || pRes.isFailure || profileFromCache) {
                    return Result.failure(
                        uRes.exceptionOrNull()
                            ?: pRes.exceptionOrNull()
                            ?: IllegalStateException("Server profile unavailable; keeping local data.")
                    )
                }
                return Result.success(null)
            }

            fun readStrings(snap: com.google.firebase.firestore.DocumentSnapshot?, key: String): Set<String> {
                if (snap == null || !snap.exists()) return emptySet()
                val list = snap.get(key) as? List<*> ?: return emptySet()
                return list.filterIsInstance<String>().map { it.trim() }.filter { it.isNotBlank() }.toSet()
            }

            val pGoalHours = primarySnap?.getLong("dailyGoalHours")?.toInt()?.takeIf { it in 1..20 }
            val uGoalHours = userSnap?.getLong("dailyGoalHours")?.toInt()?.takeIf { it in 1..20 }
            val pGoalMins = primarySnap?.getLong("dailyGoalMinutes")?.toInt()?.takeIf { it in 60..1200 }
            val uGoalMins = userSnap?.getLong("dailyGoalMinutes")?.toInt()?.takeIf { it in 60..1200 }
            val pTarget = primarySnap?.getDouble("dailyTargetHours")?.toFloat()?.takeIf { it in 1f..20f }
                ?: pGoalMins?.let { (it / 60f).coerceIn(1f, 20f) }
                ?: pGoalHours?.toFloat()
            val uTarget = userSnap?.getDouble("dailyTargetHours")?.toFloat()?.takeIf { it in 1f..20f }
                ?: uGoalMins?.let { (it / 60f).coerceIn(1f, 20f) }
                ?: uGoalHours?.toFloat()
            val pDocUpdated = primarySnap?.getLong("updatedAtMs") ?: 0L
            val uDocUpdated = userSnap?.getLong("updatedAtMs") ?: 0L
            val pTargetUpdated = primarySnap?.getLong("dailyTargetUpdatedAtMs")
                ?: if (pTarget != null) pDocUpdated else 0L
            val uTargetUpdated = userSnap?.getLong("dailyTargetUpdatedAtMs")
                ?: if (uTarget != null) uDocUpdated else 0L
            val useUserTarget = uTarget != null && (pTarget == null || uTargetUpdated > pTargetUpdated)

            val resolvedTarget = if (useUserTarget) uTarget else pTarget
            val resolvedTargetUpdated = if (useUserTarget) uTargetUpdated else pTargetUpdated
            val resolvedGoalHours = if (useUserTarget) uGoalHours else pGoalHours
            val resolvedGoalMins = if (useUserTarget) uGoalMins else pGoalMins

            val purchasedThemes = readStrings(userSnap, "purchasedThemes") + readStrings(primarySnap, "purchasedThemes")
            val purchasedClocks = readStrings(userSnap, "purchasedClocks") + readStrings(primarySnap, "purchasedClocks")
            val purchasedBuddies = readStrings(userSnap, "purchasedStudyBuddies") + readStrings(primarySnap, "purchasedStudyBuddies")
            val purchasedSounds = readStrings(userSnap, "purchasedSounds") + readStrings(primarySnap, "purchasedSounds")

            val shieldsUser = (userSnap?.getLong("streakShields") ?: userSnap?.getLong("streakFreezes"))?.toInt()?.coerceIn(0, 2)
            val shieldsPrimary = (primarySnap?.getLong("streakShields") ?: primarySnap?.getLong("streakFreezes"))?.toInt()?.coerceIn(0, 2)
            val resolvedShields = listOfNotNull(shieldsUser, shieldsPrimary).maxOrNull()

            val uThemeTs = userSnap?.getLong("themeUpdatedAtMs") ?: 0L
            val pThemeTs = primarySnap?.getLong("themeUpdatedAtMs") ?: 0L
            val useUserTheme = uThemeTs >= pThemeTs && (
                !userSnap?.getString("theme").isNullOrBlank() ||
                    !userSnap?.getString("paletteId").isNullOrBlank()
                )
            val themeSnap = if (useUserTheme) userSnap else primarySnap
            val resolvedThemeTs = maxOf(uThemeTs, pThemeTs)
            val payload = RemoteProfilePayload(
                displayName = primarySnap?.getString("displayName")?.takeIf { it.isNotBlank() }
                    ?: userSnap?.getString("displayName").orEmpty(),
                username = primarySnap?.getString("username")?.takeIf { it.isNotBlank() }
                    ?: userSnap?.getString("username").orEmpty(),
                gender = primarySnap?.getString("gender")?.takeIf { it.isNotBlank() }
                    ?: userSnap?.getString("gender").orEmpty(),
                studyTrack = primarySnap?.getString("studyTrack")?.takeIf { it.isNotBlank() }
                    ?: userSnap?.getString("studyTrack").orEmpty(),
                dailyGoalHours = resolvedGoalHours,
                dailyGoalMinutes = resolvedGoalMins,
                dailyTargetHours = resolvedTarget,
                dailyTargetUpdatedAtMs = resolvedTargetUpdated,
                profileCompleted = (primarySnap?.getBoolean("profileCompleted") == true) ||
                    (userSnap?.getBoolean("profileCompleted") == true),
                updatedAtMs = maxOf(pDocUpdated, uDocUpdated),
                proUnlocked = (userSnap?.getBoolean("proUnlocked") == true) ||
                    (userSnap?.getBoolean("allLooksUnlocked") == true) ||
                    (primarySnap?.getBoolean("proUnlocked") == true) ||
                    (primarySnap?.getBoolean("allLooksUnlocked") == true),
                unlockedLooks = readStrings(userSnap, "unlockedLooks") + readStrings(primarySnap, "unlockedLooks") + purchasedThemes,
                unlockedPalettes = readStrings(userSnap, "unlockedPalettes") + readStrings(primarySnap, "unlockedPalettes"),
                unlockedAccents = readStrings(userSnap, "unlockedAccents") + readStrings(primarySnap, "unlockedAccents"),
                unlockedWallpapers = readStrings(userSnap, "unlockedWallpapers") + readStrings(primarySnap, "unlockedWallpapers"),
                unlockedClockStyles = readStrings(userSnap, "unlockedClockStyles") + readStrings(primarySnap, "unlockedClockStyles") + purchasedClocks,
                unlockedSounds = readStrings(userSnap, "unlockedSounds") + readStrings(primarySnap, "unlockedSounds") + purchasedSounds,
                unlockedChimes = readStrings(userSnap, "unlockedChimes") + readStrings(primarySnap, "unlockedChimes"),
                unlockedSkins = readStrings(userSnap, "unlockedSkins") + readStrings(primarySnap, "unlockedSkins") + purchasedBuddies,
                unlockedBuddyDesigns = readStrings(userSnap, "unlockedBuddyDesigns") + readStrings(primarySnap, "unlockedBuddyDesigns"),
                unlockedPromoBadges = readStrings(userSnap, "unlockedPromoBadges") + readStrings(primarySnap, "unlockedPromoBadges"),
                xp = maxOf(
                    (userSnap?.getLong("xp") ?: 0L).toInt().coerceAtLeast(0),
                    (primarySnap?.getLong("xp") ?: 0L).toInt().coerceAtLeast(0)
                ),
                coins = maxOf(
                    (userSnap?.getLong("coins") ?: 0L).toInt().coerceAtLeast(0),
                    (primarySnap?.getLong("coins") ?: 0L).toInt().coerceAtLeast(0)
                ),
                streak = maxOf(
                    (userSnap?.getLong("streak") ?: 0L).toInt().coerceAtLeast(0),
                    (primarySnap?.getLong("streak") ?: 0L).toInt().coerceAtLeast(0)
                ),
                bestStreak = maxOf(
                    (userSnap?.getLong("bestStreak") ?: userSnap?.getLong("longestStreak") ?: 0L).toInt().coerceAtLeast(0),
                    (primarySnap?.getLong("bestStreak") ?: primarySnap?.getLong("longestStreak") ?: 0L).toInt().coerceAtLeast(0)
                ),
                streakShields = resolvedShields,
                recoveryBalanceMinutes = maxOf(
                    (userSnap?.getLong("recoveryBalanceMinutes") ?: userSnap?.getLong("recoveryBalance") ?: 0L).toInt().coerceIn(0, 600),
                    (primarySnap?.getLong("recoveryBalanceMinutes") ?: primarySnap?.getLong("recoveryBalance") ?: 0L).toInt().coerceIn(0, 600)
                ),
                comebackBadgeEarnedCount = maxOf(
                    (userSnap?.getLong("comebackBadgeEarnedCount") ?: 0L).toInt().coerceAtLeast(0),
                    (primarySnap?.getLong("comebackBadgeEarnedCount") ?: 0L).toInt().coerceAtLeast(0)
                ),
                theme = themeSnap?.getString("theme")?.takeIf { it.isNotBlank() },
                themeUpdatedAtMs = resolvedThemeTs,
                lookId = themeSnap?.getString("lookId")?.takeIf { it.isNotBlank() },
                paletteId = themeSnap?.getString("paletteId")?.takeIf { it.isNotBlank() },
                accentId = themeSnap?.getString("accentId")?.takeIf { it.isNotBlank() },
                wallpaperId = themeSnap?.getString("wallpaperId")?.takeIf { it.isNotBlank() },
                isFromCache = profileFromCache
            )
            Result.success(payload)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Result.failure(e)
        }
    }

    private fun extractPermanentSummaryFromJson(
        rawStateJson: String,
        proUnlocked: Boolean,
        nowMs: Long
    ): Map<String, Any> = try {
        val root = org.json.JSONObject(rawStateJson)
        val pObj = root.optJSONObject("personalization") ?: org.json.JSONObject()

        fun arrToList(obj: org.json.JSONObject, key: String): List<String> {
            val arr = obj.optJSONArray(key) ?: return emptyList()
            val out = mutableListOf<String>()
            for (i in 0 until arr.length()) {
                val s = arr.optString(i, "").trim()
                if (s.isNotEmpty()) out.add(s)
            }
            return out.distinct()
        }

        val unlockedLooks = arrToList(pObj, "unlockedLooks")
        val unlockedPalettes = arrToList(pObj, "unlockedPalettes")
        val unlockedAccents = arrToList(pObj, "unlockedAccents")
        val unlockedWallpapers = arrToList(pObj, "unlockedWallpapers")
        val unlockedClockStyles = arrToList(pObj, "unlockedClockStyles")
        val unlockedSounds = arrToList(pObj, "unlockedSounds")
        val unlockedChimes = arrToList(pObj, "unlockedChimes")
        val unlockedSkins = arrToList(pObj, "unlockedSkins")
        val unlockedBuddyDesigns = arrToList(pObj, "unlockedBuddyDesigns")
        val unlockedPromoBadges = arrToList(pObj, "unlockedPromoBadges")
        val xp = root.optInt("xp", root.optInt("lifetimeXp", 0)).coerceAtLeast(0)
        val coins = root.optInt("xpBalance", root.optInt("spendableXp", xp)).coerceAtLeast(0)
        val streak = root.optInt("streak", root.optInt("streakDays", 0)).coerceAtLeast(0)
        val bestStreak = root.optInt("longestStreak", root.optInt("bestStreak", streak)).coerceAtLeast(streak)
        val shields = root.optInt("streakFreezes", 0).coerceIn(0, 2)
        val recoveryMins = pObj.optInt("recoveryBalanceMinutes", 0).coerceIn(0, 600)
        val comebackCount = pObj.optInt("comebackBadgeEarnedCount", 0).coerceAtLeast(0)

        val summary = hashMapOf<String, Any>(
            "proUnlocked" to (proUnlocked || pObj.optBoolean("proUnlocked", pObj.optBoolean("allLooksUnlocked", false))),
            "allLooksUnlocked" to (proUnlocked || pObj.optBoolean("allLooksUnlocked", false)),
            "purchasedThemes" to (unlockedLooks + unlockedPalettes).distinct(),
            "purchasedClocks" to unlockedClockStyles,
            "purchasedStudyBuddies" to (unlockedSkins + unlockedBuddyDesigns).distinct(),
            "purchasedSounds" to (unlockedSounds + unlockedChimes).distinct(),
            "unlockedLooks" to unlockedLooks,
            "unlockedPalettes" to unlockedPalettes,
            "unlockedAccents" to unlockedAccents,
            "unlockedWallpapers" to unlockedWallpapers,
            "unlockedClockStyles" to unlockedClockStyles,
            "unlockedSounds" to unlockedSounds,
            "unlockedChimes" to unlockedChimes,
            "unlockedSkins" to unlockedSkins,
            "unlockedBuddyDesigns" to unlockedBuddyDesigns,
            "unlockedPromoBadges" to unlockedPromoBadges,
            "xp" to xp,
            "coins" to coins,
            "streak" to streak,
            "bestStreak" to bestStreak,
            "streakShields" to shields,
            "streakFreezes" to shields,
            "recoveryBalance" to recoveryMins,
            "recoveryBalanceMinutes" to recoveryMins,
            "comebackBadgeEarnedCount" to comebackCount,
            "clockStyle" to root.optString("clockStyle", ""),
            "clockFont" to root.optString("clockFont", ""),
            "ambientSound" to root.optString("ambientSound", ""),
            "chimeTone" to root.optString("chimeTone", ""),
            "continuousMode" to root.optBoolean("continuousMode", false),
            "autoPomodoro" to root.optBoolean("autoPomodoro", false),
            "autoFullscreenOnStart" to root.optBoolean("autoFullscreenOnStart", true),
            "languageCode" to pObj.optString("languageCode", ""),
            "hasSeenOnboarding" to pObj.optBoolean("hasSeenOnboarding", false),
            "tourCompleted" to pObj.optBoolean("tourCompleted", false),
            "updatedAtMs" to nowMs
        )
        if (root.has("plannerDailyHours") || root.has("dailyGoalMinutes")) {
            val rawHours = if (root.has("plannerDailyHours")) {
                root.optDouble("plannerDailyHours", 4.0).toFloat()
            } else {
                root.optInt("dailyGoalMinutes", 240) / 60f
            }
            val snapped = (Math.round(rawHours * 2f) / 2f).coerceIn(1f, 20f)
            val mins = Math.round(snapped * 60f).coerceIn(60, 1200)
            summary["dailyTargetHours"] = snapped.toDouble()
            summary["dailyGoalHours"] = kotlin.math.round(snapped).toInt().coerceIn(1, 20)
            summary["dailyGoalMinutes"] = mins
            summary["dailyTargetUpdatedAtMs"] = root.optLong("dailyTargetUpdatedAtMs", 0L)
        }
        val themeVal = root.optString("theme", "").trim()
        if (themeVal.isNotEmpty()) {
            summary["theme"] = themeVal
            summary["themeUpdatedAtMs"] = root.optLong("themeUpdatedAtMs", 0L)
            summary["lookId"] = pObj.optString("lookId", "")
            summary["paletteId"] = pObj.optString("paletteId", "")
            summary["accentId"] = pObj.optString("accentId", "")
            summary["wallpaperId"] = pObj.optString("wallpaperId", "")
        }
        summary
    } catch (_: Throwable) {
        emptyMap()
    }

    /**
     * Immediately merges all permanent purchases, unlocks, and milestones into `users/{uid}`
     * and `users/{uid}/studyflow/profile` using `SetOptions.merge()` (never overwrites).
     */
    suspend fun pushEntitlementsSnapshot(
        state: StudyFlowUiState,
        updatedAtMs: Long = System.currentTimeMillis(),
        expectedUid: String? = null
    ): Result<Unit> {
        if (!isFirebaseConfigured()) {
            return Result.failure(IllegalStateException(UNAVAILABLE_MESSAGE))
        }
        val user = currentFirebaseUser()
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val targetUid = user.uid
        if (expectedUid != null && targetUid != expectedUid) {
            return Result.failure(CancellationException("Account changed before entitlements push."))
        }
        val db = firestoreDb()
            ?: return Result.failure(IllegalStateException(UNAVAILABLE_MESSAGE))
        val p = state.personalization
        val payload = hashMapOf<String, Any>(
            "proUnlocked" to p.proUnlocked,
            "allLooksUnlocked" to p.allLooksUnlocked,
            "purchasedThemes" to (p.unlockedLooks + p.unlockedPalettes).toList().sorted(),
            "purchasedClocks" to p.unlockedClockStyles.toList().sorted(),
            "purchasedStudyBuddies" to (p.unlockedSkins + p.unlockedBuddyDesigns).toList().sorted(),
            "purchasedSounds" to (p.unlockedSounds + p.unlockedChimes).toList().sorted(),
            "unlockedLooks" to p.unlockedLooks.toList().sorted(),
            "unlockedPalettes" to p.unlockedPalettes.toList().sorted(),
            "unlockedAccents" to p.unlockedAccents.toList().sorted(),
            "unlockedWallpapers" to p.unlockedWallpapers.toList().sorted(),
            "unlockedClockStyles" to p.unlockedClockStyles.toList().sorted(),
            "unlockedSounds" to p.unlockedSounds.toList().sorted(),
            "unlockedChimes" to p.unlockedChimes.toList().sorted(),
            "unlockedSkins" to p.unlockedSkins.toList().sorted(),
            "unlockedBuddyDesigns" to p.unlockedBuddyDesigns.toList().sorted(),
            "unlockedPromoBadges" to p.unlockedPromoBadges.toList().sorted(),
            "xp" to state.lifetimeXp.coerceAtLeast(0),
            "coins" to state.spendableXp.coerceAtLeast(0),
            "streak" to state.streakDays.coerceAtLeast(0),
            "bestStreak" to state.insights.longestStreakDays.coerceAtLeast(state.streakDays),
            "streakShields" to state.insights.streakFreezes.coerceIn(0, 2),
            "streakFreezes" to state.insights.streakFreezes.coerceIn(0, 2),
            "recoveryBalance" to p.recoveryBalanceMinutes.coerceIn(0, 600),
            "recoveryBalanceMinutes" to p.recoveryBalanceMinutes.coerceIn(0, 600),
            "comebackBadgeEarnedCount" to p.comebackBadgeEarnedCount.coerceAtLeast(0),
            "updatedAtMs" to updatedAtMs
        )
        return try {
            withContext(Dispatchers.IO) {
                val userDocRef = db.collection("users").document(targetUid)
                val profileRef = userDocRef.collection("studyflow").document("profile")
                val batch = db.batch()
                batch.set(userDocRef, payload, SetOptions.merge())
                batch.set(profileRef, payload, SetOptions.merge())
                batch.commit().awaitTask()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Result.failure(e)
        }
    }

    /**
     * Persists the user's daily study target directly to both `users/{uid}` and
     * `users/{uid}/studyflow/profile` with an explicit timestamp so cloud sync never
     * overwrites a newly saved target with a stale default.
     */
    suspend fun pushDailyTarget(
        dailyTargetHours: Float,
        dailyGoalMinutes: Int,
        updatedAtMs: Long,
        expectedUid: String? = null
    ): Result<Unit> {
        if (!isFirebaseConfigured()) {
            return Result.failure(IllegalStateException(UNAVAILABLE_MESSAGE))
        }
        val user = currentFirebaseUser()
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val targetUid = user.uid
        if (expectedUid != null && targetUid != expectedUid) {
            return Result.failure(CancellationException("Account changed before target push."))
        }
        val db = firestoreDb()
            ?: return Result.failure(IllegalStateException(UNAVAILABLE_MESSAGE))
        val safeTargetHours = dailyTargetHours.coerceIn(1f, 20f)
        val safeGoalHours = kotlin.math.round(safeTargetHours).toInt().coerceIn(1, 20)
        val safeGoalMinutes = dailyGoalMinutes.coerceIn(60, 1200)
        val payload = hashMapOf<String, Any>(
            "dailyGoalHours" to safeGoalHours,
            "dailyTargetHours" to safeTargetHours.toDouble(),
            "dailyGoalMinutes" to safeGoalMinutes,
            "dailyTargetUpdatedAtMs" to updatedAtMs,
            "updatedAtMs" to updatedAtMs
        )
        return try {
            withContext(Dispatchers.IO) {
                val userDocRef = db.collection("users").document(targetUid)
                val profileRef = userDocRef.collection("studyflow").document("profile")
                val batch = db.batch()
                batch.set(userDocRef, payload, SetOptions.merge())
                batch.set(profileRef, payload, SetOptions.merge())
                batch.commit().awaitTask()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Result.failure(e)
        }
    }

    /**
     * Persists the user's Streak Shield count directly to `users/{uid}` and
     * `users/{uid}/studyflow/profile` so shields survive reinstalls and device changes.
     */
    suspend fun pushStreakShields(
        streakFreezes: Int,
        updatedAtMs: Long,
        expectedUid: String? = null
    ): Result<Unit> {
        if (!isFirebaseConfigured()) {
            return Result.failure(IllegalStateException(UNAVAILABLE_MESSAGE))
        }
        val user = currentFirebaseUser()
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val targetUid = user.uid
        if (expectedUid != null && targetUid != expectedUid) {
            return Result.failure(CancellationException("Account changed before shield push."))
        }
        val db = firestoreDb()
            ?: return Result.failure(IllegalStateException(UNAVAILABLE_MESSAGE))
        val safeFreezes = streakFreezes.coerceIn(0, 2)
        val payload = hashMapOf<String, Any>(
            "streakFreezes" to safeFreezes,
            "updatedAtMs" to updatedAtMs
        )
        return try {
            withContext(Dispatchers.IO) {
                val userDocRef = db.collection("users").document(targetUid)
                val profileRef = userDocRef.collection("studyflow").document("profile")
                val batch = db.batch()
                batch.set(userDocRef, payload, SetOptions.merge())
                batch.set(profileRef, payload, SetOptions.merge())
                batch.commit().awaitTask()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Result.failure(e)
        }
    }

    /**
     * Persists Focus Debt / Weekend Recovery balance & Comeback badge count to `users/{uid}`
     * and `users/{uid}/studyflow/profile`.
     */
    suspend fun pushRecoveryBalance(
        recoveryBalanceMinutes: Int,
        comebackBadgeEarnedCount: Int,
        updatedAtMs: Long,
        expectedUid: String? = null
    ): Result<Unit> {
        if (!isFirebaseConfigured()) {
            return Result.failure(IllegalStateException(UNAVAILABLE_MESSAGE))
        }
        val user = currentFirebaseUser()
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val targetUid = user.uid
        if (expectedUid != null && targetUid != expectedUid) {
            return Result.failure(CancellationException("Account changed before recovery push."))
        }
        val db = firestoreDb()
            ?: return Result.failure(IllegalStateException(UNAVAILABLE_MESSAGE))
        val payload = hashMapOf<String, Any>(
            "recoveryBalanceMinutes" to recoveryBalanceMinutes.coerceIn(0, 600),
            "comebackBadgeEarnedCount" to comebackBadgeEarnedCount.coerceAtLeast(0),
            "updatedAtMs" to updatedAtMs
        )
        return try {
            withContext(Dispatchers.IO) {
                val userDocRef = db.collection("users").document(targetUid)
                val profileRef = userDocRef.collection("studyflow").document("profile")
                val batch = db.batch()
                batch.set(userDocRef, payload, SetOptions.merge())
                batch.set(profileRef, payload, SetOptions.merge())
                batch.commit().awaitTask()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Result.failure(e)
        }
    }

    /**
     * Attaches a lightweight real-time snapshot listener on the `leaderboard` entries
     * marked `isStudying == true` (updated within 15 min) for the minimal live focusing counter pill.
     * Caller MUST detach the returned [ListenerRegistration] in `onStop()` / `onCleared()`.
     */
    fun observeLiveFocusingCount(
        onUpdate: (LivePresenceSnapshot) -> Unit
    ): ListenerRegistration? {
        val db = firestoreDb() ?: return null
        return runCatching {
            db.collection("leaderboard")
                .whereEqualTo("isStudying", true)
                .limit(250)
                .addSnapshotListener { snap, error ->
                    if (error != null || snap == null) return@addSnapshotListener
                    val cutoffMs = System.currentTimeMillis() - 20L * 60L * 1000L
                    val activeCount = snap.documents.count { doc ->
                        val updated = doc.getLong("updatedAt") ?: 0L
                        updated == 0L || updated >= cutoffMs
                    }
                    onUpdate(
                        LivePresenceSnapshot(
                            focusingNowCount = activeCount.coerceAtLeast(0),
                            isLiveFromCloud = true
                        )
                    )
                }
        }.getOrNull()
    }

    /**
     * Attaches a real-time Firestore listener for a single Study Room document (`rooms/{roomId}`).
     * Caller MUST detach the returned [ListenerRegistration] in `onStop()` / `onCleared()`.
     */
    fun observeStudyRoom(
        roomIdOrCode: String,
        onUpdate: (StudyRoom?) -> Unit
    ): ListenerRegistration? {
        val clean = roomIdOrCode.trim().uppercase(Locale.ROOT)
        if (clean.length !in 4..12) return null
        val db = firestoreDb() ?: return null
        val myUid = currentFirebaseUser()?.uid.orEmpty()
        return runCatching {
            db.collection(ROOMS_COLLECTION).document(clean)
                .addSnapshotListener { snap, error ->
                    if (error != null || snap == null) return@addSnapshotListener
                    if (!snap.exists()) {
                        // Never bounce a user out of a room due to an empty local cache snapshot
                        // before the server confirms the room was deleted.
                        if (!snap.metadata.isFromCache) {
                            onUpdate(null)
                        }
                        return@addSnapshotListener
                    }
                    onUpdate(parseStudyRoomSnapshot(snap, clean, myUid))
                }
        }.getOrNull()
    }

    private fun parseStudyRoomSnapshot(
        snap: com.google.firebase.firestore.DocumentSnapshot,
        fallbackId: String,
        myUid: String
    ): StudyRoom {
        val rawMembers = snap.get("members") as? Map<*, *> ?: emptyMap<Any?, Any?>()
        val nudgesMap = snap.get("nudges") as? Map<*, *> ?: emptyMap<Any?, Any?>()
        val staleCutoffMs = System.currentTimeMillis() - 20L * 60L * 1000L

        val members = rawMembers.entries.mapNotNull { (_, rawData) ->
            val data = rawData as? Map<*, *> ?: return@mapNotNull null
            val uid = (data["uid"] as? String).orEmpty()
            val lastNudgeKey = "${myUid}_${uid}"
            val lastNudgedMs = (nudgesMap[lastNudgeKey] as? Number)?.toLong() ?: 0L
            val updatedAtMs = (data["updatedAtMs"] as? Number)?.toLong() ?: 0L
            val rawStudying = (data["isStudying"] as? Boolean) ?: false
            val activeStudying = rawStudying && (updatedAtMs == 0L || updatedAtMs >= staleCutoffMs)
            StudyRoomMember(
                uid = uid,
                username = (data["username"] as? String).orEmpty(),
                displayName = (data["displayName"] as? String)?.takeIf { it.isNotBlank() } ?: "Scholar",
                weekMinutes = (data["weekMinutes"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0,
                todayMinutes = (data["todayMinutes"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0,
                streakDays = (data["streakDays"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0,
                isStudying = activeStudying,
                updatedAtMs = updatedAtMs,
                lastNudgedAtMs = lastNudgedMs,
                isCompanion = false
            )
        }.sortedWith(
            compareByDescending<StudyRoomMember> { it.todayMinutes }
                .thenByDescending { it.isStudying }
                .thenByDescending { it.weekMinutes }
        )

        val resolvedId = snap.getString("roomId")?.takeIf { it.isNotBlank() } ?: snap.id.ifBlank { fallbackId }
        val resolvedCode = snap.getString("code")?.takeIf { it.isNotBlank() } ?: resolvedId
        val curatedSpec = CuratedFocusRooms.specForCode(resolvedId) ?: CuratedFocusRooms.specForCode(resolvedCode)
        val isPublic = (snap.getBoolean("isPublic") ?: false) || CuratedFocusRooms.isPublicCode(resolvedId)
        val isPinnedGlobal = (snap.getBoolean("isPinnedGlobal") ?: false) ||
            resolvedId.equals(CuratedFocusRooms.GLOBAL_HALL_CODE, ignoreCase = true) ||
            curatedSpec?.isPinnedGlobal == true
        val maxCapRaw = snap.getLong("maxCapacity")?.toInt()
        val maxCapacity = when {
            maxCapRaw != null && isPublic -> maxCapRaw.coerceIn(50, 1000)
            maxCapRaw != null -> maxCapRaw.coerceIn(2, 100)
            isPublic -> curatedSpec?.defaultCapacity ?: DEFAULT_PUBLIC_CAPACITY
            else -> DEFAULT_PRIVATE_CAPACITY
        }
        val companionsEnabled = snap.getBoolean("companionsEnabled") ?: isPublic
        val subjectTag = snap.getString("subjectTag")?.takeIf { it.isNotBlank() }
            ?: curatedSpec?.tag
            ?: "Silent Focus"

        @Suppress("UNCHECKED_CAST")
        val reactionMap = snap.get("lastReaction") as? Map<String, Any>
        val lastReaction = reactionMap?.let { rm ->
            val id = (rm["id"] as? String).orEmpty()
            if (id.isBlank()) null
            else RoomReactionEvent(
                id = id,
                roomCode = resolvedCode,
                senderUid = (rm["senderUid"] as? String).orEmpty(),
                senderLabel = (rm["senderLabel"] as? String).orEmpty(),
                type = RoomReactionType.fromKey(rm["type"] as? String),
                createdAtMs = (rm["createdAtMs"] as? Number)?.toLong() ?: 0L
            )
        }

        return StudyRoom(
            code = resolvedCode.uppercase(Locale.ROOT),
            name = snap.getString("name")?.takeIf { it.isNotBlank() } ?: (curatedSpec?.name ?: "Focus Room"),
            hostUid = snap.getString("hostUid").orEmpty(),
            members = members,
            createdAtMs = snap.getLong("createdAtMs") ?: 0L,
            isPublic = isPublic,
            description = snap.getString("description").orEmpty().ifBlank { curatedSpec?.subtitle.orEmpty() },
            roomId = resolvedId.uppercase(Locale.ROOT),
            subjectTag = subjectTag,
            maxCapacity = maxCapacity,
            companionsEnabled = companionsEnabled,
            isPinnedGlobal = isPinnedGlobal,
            lastReaction = lastReaction
        )
    }

    fun requiresPasswordReauthForDelete(): Boolean {
        val user = currentFirebaseUser() ?: return false
        return user.providerData.any { it.providerId == EmailAuthProvider.PROVIDER_ID }
    }

    fun requiresGoogleReauthForDelete(): Boolean {
        val user = currentFirebaseUser() ?: return false
        return !requiresPasswordReauthForDelete() &&
            user.providerData.any { it.providerId == GoogleAuthProvider.PROVIDER_ID }
    }

    /**
     * Prompts Credential Manager for a fresh Google ID token to re-authenticate before
     * deleting cloud account data.
     */
    suspend fun requestGoogleIdTokenForReauth(activityContext: Context): Result<String> {
        if (!isFirebaseConfigured()) {
            return Result.failure(IllegalStateException(UNAVAILABLE_MESSAGE))
        }
        val webClientId = getWebClientId()
        if (webClientId.isBlank()) {
            return Result.failure(IllegalStateException("Google sign-in configuration is missing."))
        }
        return try {
            val credentialManager = CredentialManager.create(activityContext)
            val signInWithGoogleOption = GetSignInWithGoogleOption.Builder(webClientId).build()
            val response = try {
                credentialManager.getCredential(
                    request = GetCredentialRequest.Builder()
                        .addCredentialOption(signInWithGoogleOption)
                        .build(),
                    context = activityContext
                )
            } catch (cancel: GetCredentialCancellationException) {
                throw cancel
            } catch (_: GetCredentialException) {
                val googleIdOption = GetGoogleIdOption.Builder()
                    .setServerClientId(webClientId)
                    .setFilterByAuthorizedAccounts(true)
                    .setAutoSelectEnabled(false)
                    .build()
                credentialManager.getCredential(
                    request = GetCredentialRequest.Builder()
                        .addCredentialOption(googleIdOption)
                        .build(),
                    context = activityContext
                )
            }
            val credential = response.credential
            if (credential !is CustomCredential ||
                credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                return Result.failure(IllegalStateException("Could not verify your Google account."))
            }
            val token = GoogleIdTokenCredential.createFrom(credential.data).idToken
            if (token.isBlank()) {
                return Result.failure(IllegalStateException("Google verification token was empty."))
            }
            Result.success(token)
        } catch (cancel: GetCredentialCancellationException) {
            Result.failure(CancellationException("Account verification cancelled."))
        } catch (e: Throwable) {
            Result.failure(IllegalStateException(e.localizedMessage ?: "Google re-authentication failed."))
        }
    }

    /**
     * Permanently deletes the user's Firestore data (`users/{uid}`, `users/{uid}/studyflow/state`, `profile`,
     * `leaderboard/{uid}`, and `usernames/{username}` if owned by `uid`) and Firebase Auth account
     * (Play Store Account Deletion policy).
     *
     * Safety guarantees:
     * 1. Re-authenticates BEFORE touching any Firestore data.
     * 2. Reports every deletion failure honestly; never returns false success.
     */
    suspend fun deleteAccount(
        username: String = "",
        reauthPassword: String? = null,
        googleIdToken: String? = null
    ): Result<Unit> =
        deleteCurrentUserAccount(
            username = username,
            reauthPassword = reauthPassword,
            googleIdToken = googleIdToken
        )

    suspend fun deleteCurrentUserAccount(
        username: String = "",
        reauthPassword: String? = null,
        googleIdToken: String? = null
    ): Result<Unit> {
        val user = currentFirebaseUser()
            ?: return Result.failure(IllegalStateException("Not signed in"))
        _accountState.update { it.copy(isBusy = true, statusMessage = null) }

        return try {
            // 1. Re-authenticate BEFORE deleting any Firestore documents.
            val hasPassword = user.providerData.any { it.providerId == EmailAuthProvider.PROVIDER_ID }
            val hasGoogle = user.providerData.any { it.providerId == GoogleAuthProvider.PROVIDER_ID }
            when {
                hasPassword -> {
                    val email = user.email?.takeIf { it.isNotBlank() }
                        ?: throw IllegalStateException("Account email is missing; please sign in again.")
                    val pw = reauthPassword?.takeIf { it.isNotEmpty() }
                        ?: throw IllegalStateException("Enter your password to confirm account deletion.")
                    withContext(Dispatchers.IO) {
                        user.reauthenticate(EmailAuthProvider.getCredential(email, pw)).awaitTask()
                    }
                }
                hasGoogle -> {
                    val token = googleIdToken?.takeIf { it.isNotBlank() }
                        ?: throw IllegalStateException("Please re-authenticate with Google before deleting your account.")
                    withContext(Dispatchers.IO) {
                        user.reauthenticate(GoogleAuthProvider.getCredential(token, null)).awaitTask()
                    }
                }
                else -> {
                    throw IllegalStateException("Please sign out, sign in again, and retry account deletion.")
                }
            }

            // 2. Delete all user-owned Firestore documents and collect any failures (never swallow errors).
            val db = firestoreDb()
                ?: throw IllegalStateException("Cloud database is unavailable. Your account was not deleted.")
            val deleteErrors = mutableListOf<String>()
            withContext(Dispatchers.IO) {
                val uid = user.uid
                val userDocRef = db.collection("users").document(uid)

                val resolvedUsername = normalizeUsername(username).ifBlank {
                    try {
                        val prof = userDocRef.collection("studyflow").document("profile").get().awaitTask()
                        normalizeUsername(prof.getString("username").orEmpty())
                    } catch (e: Throwable) {
                        deleteErrors.add("profile lookup (${e.localizedMessage ?: "failed"})")
                        ""
                    }
                }

                try {
                    userDocRef.collection("studyflow").document("state").delete().awaitTask()
                } catch (e: Throwable) {
                    deleteErrors.add("cloud state (${e.localizedMessage ?: "failed"})")
                }
                try {
                    userDocRef.collection("studyflow").document("profile").delete().awaitTask()
                } catch (e: Throwable) {
                    deleteErrors.add("cloud profile (${e.localizedMessage ?: "failed"})")
                }
                try {
                    db.collection("leaderboard").document(uid).delete().awaitTask()
                } catch (e: Throwable) {
                    deleteErrors.add("leaderboard entry (${e.localizedMessage ?: "failed"})")
                }
                if (resolvedUsername.isNotEmpty()) {
                    try {
                        val nameRef = db.collection("usernames").document(resolvedUsername)
                        val nameSnap = nameRef.get().awaitTask()
                        if (nameSnap.exists() && nameSnap.getString("uid") == uid) {
                            nameRef.delete().awaitTask()
                        }
                    } catch (e: Throwable) {
                        deleteErrors.add("username (${e.localizedMessage ?: "failed"})")
                    }
                }
                try {
                    userDocRef.delete().awaitTask()
                } catch (e: Throwable) {
                    deleteErrors.add("user record (${e.localizedMessage ?: "failed"})")
                }
            }

            if (deleteErrors.isNotEmpty()) {
                val msg = "Could not delete all cloud data: ${deleteErrors.joinToString(", ")}. Your account was not removed."
                _accountState.update { it.copy(isBusy = false, statusMessage = msg) }
                return Result.failure(IllegalStateException(msg))
            }

            // 3. Delete Firebase Auth account only after Firestore cleanup succeeds.
            withContext(Dispatchers.IO) {
                user.delete().awaitTask()
            }

            try {
                CredentialManager.create(appContext).clearCredentialState(ClearCredentialStateRequest())
            } catch (_: Throwable) {
            }
            prefs.edit().clear().commit()
            resetSocialPresenceCache()
            _accountState.value = CloudAccountState(
                isConfigured = isFirebaseConfigured(),
                isSignedIn = false,
                isBusy = false,
                uid = null,
                lastSyncedAtMs = 0L,
                syncStatus = CloudSyncStatus.IDLE,
                statusMessage = "Account deleted"
            )
            Result.success(Unit)
        } catch (_: FirebaseAuthRecentLoginRequiredException) {
            val msg = "Recent sign-in required. Please re-authenticate and try deleting again."
            _accountState.update { it.copy(isBusy = false, statusMessage = msg) }
            Result.failure(IllegalStateException(msg))
        } catch (e: FirebaseAuthInvalidCredentialsException) {
            val msg = "Incorrect password. Account deletion was cancelled and your data is safe."
            _accountState.update { it.copy(isBusy = false, statusMessage = msg) }
            Result.failure(IllegalStateException(msg))
        } catch (e: Throwable) {
            val msg = e.localizedMessage?.takeIf { it.isNotBlank() }
                ?: "Unable to delete account right now. Please try again."
            _accountState.update { it.copy(isBusy = false, statusMessage = msg) }
            Result.failure(IllegalStateException(msg, e))
        }
    }

    // =========================================================================
    // Social, Competitive Leaderboard, Study Circles & Nudges (offline-safe)
    // =========================================================================

    private val usernameRegex = Regex("^[a-z0-9_]{3,18}$")

    fun normalizeUsername(raw: String): String =
        raw.trim().removePrefix("@").lowercase(Locale.ROOT)

    fun isValidUsername(raw: String): Boolean =
        usernameRegex.matches(normalizeUsername(raw))

    /**
     * Atomically claims a unique lowercase @username via Firestore transaction at `usernames/{username}`.
     */
    suspend fun claimUsername(rawUsername: String, previousUsername: String = ""): Result<String> {
        val clean = normalizeUsername(rawUsername)
        if (!usernameRegex.matches(clean)) {
            return Result.failure(
                IllegalArgumentException("Use 3–18 lowercase letters, numbers, or underscore.")
            )
        }
        val user = currentFirebaseUser()
            ?: return Result.failure(IllegalStateException("Sign in first to claim a @username."))
        val db = firestoreDb()
            ?: return Result.failure(IllegalStateException(UNAVAILABLE_MESSAGE))

        return try {
            val prevClean = normalizeUsername(previousUsername)
            val nowMs = System.currentTimeMillis()
            withContext(Dispatchers.IO) {
                db.runTransaction { tx ->
                    val targetRef = db.collection("usernames").document(clean)
                    val targetSnap = tx.get(targetRef)
                    val existingUid = targetSnap.getString("uid")
                    if (targetSnap.exists() && !existingUid.isNullOrBlank() && existingUid != user.uid) {
                        throw IllegalStateException("That @username is already taken.")
                    }
                    tx.set(
                        targetRef,
                        hashMapOf(
                            "uid" to user.uid,
                            "username" to clean,
                            "updatedAtMs" to nowMs
                        )
                    )
                    if (prevClean.isNotEmpty() && prevClean != clean) {
                        val oldRef = db.collection("usernames").document(prevClean)
                        val oldSnap = tx.get(oldRef)
                        if (oldSnap.exists() && oldSnap.getString("uid") == user.uid) {
                            tx.delete(oldRef)
                        }
                    }
                    clean
                }.awaitTask()
            }
            Result.success(clean)
        } catch (e: Throwable) {
            val msg = e.localizedMessage?.takeIf { it.isNotBlank() } ?: "Could not claim @username right now."
            Result.failure(IllegalStateException(msg))
        }
    }

    /**
     * Checks whether a normalized @username is free in Firestore `usernames/{username}`.
     * Returns `true` if unclaimed or already owned by the current signed-in user.
     */
    suspend fun checkUsernameAvailability(rawUsername: String): Result<Boolean> {
        val clean = normalizeUsername(rawUsername)
        if (!usernameRegex.matches(clean)) {
            return Result.success(false)
        }
        val db = firestoreDb() ?: return Result.failure(IllegalStateException(UNAVAILABLE_MESSAGE))
        val myUid = currentFirebaseUser()?.uid
        return try {
            val snap = withContext(Dispatchers.IO) {
                db.collection("usernames").document(clean).get().awaitTask()
            }
            val owner = snap.getString("uid")
            val available = !snap.exists() || owner.isNullOrBlank() || (myUid != null && owner == myUid)
            Result.success(available)
        } catch (e: Throwable) {
            Result.failure(e)
        }
    }

    /**
     * Updates the Firebase Auth display name and refreshes [accountState].
     */
    suspend fun updateDisplayName(rawName: String): Result<Unit> {
        val cleanName = rawName.trim().take(48)
        if (cleanName.isEmpty()) return Result.failure(IllegalArgumentException("Name cannot be empty."))
        val user = currentFirebaseUser() ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val req = UserProfileChangeRequest.Builder()
                .setDisplayName(cleanName)
                .build()
            withContext(Dispatchers.IO) {
                user.updateProfile(req).awaitTask()
            }
            _accountState.update { it.copy(displayName = cleanName) }
            Result.success(Unit)
        } catch (e: Throwable) {
            Result.failure(e)
        }
    }

    /**
     * Atomically reserves `usernames/{username}`, writes profile details to `users/{uid}/studyflow/profile`,
     * and updates FirebaseAuth displayName.
     */
    suspend fun completeUserProfile(
        displayName: String,
        rawUsername: String,
        previousUsername: String,
        gender: String,
        studyTrack: String,
        dailyGoalHours: Int
    ): Result<String> {
        val cleanName = displayName.trim().take(48)
        if (cleanName.length < 2) {
            return Result.failure(IllegalArgumentException("Please enter your display name."))
        }
        val cleanUser = normalizeUsername(rawUsername)
        if (!usernameRegex.matches(cleanUser)) {
            return Result.failure(IllegalArgumentException("Use 3–18 lowercase letters, numbers, or underscore."))
        }
        val user = currentFirebaseUser()
            ?: return Result.failure(IllegalStateException("Sign in first to save your profile."))
        val db = firestoreDb()
            ?: return Result.failure(IllegalStateException(UNAVAILABLE_MESSAGE))

        return try {
            val prevClean = normalizeUsername(previousUsername)
            val nowMs = System.currentTimeMillis()
            withContext(Dispatchers.IO) {
                db.runTransaction { tx ->
                    val targetRef = db.collection("usernames").document(cleanUser)
                    val targetSnap = tx.get(targetRef)
                    val existingUid = targetSnap.getString("uid")
                    if (targetSnap.exists() && !existingUid.isNullOrBlank() && existingUid != user.uid) {
                        throw IllegalStateException("That @username is already taken.")
                    }
                    tx.set(
                        targetRef,
                        hashMapOf(
                            "uid" to user.uid,
                            "username" to cleanUser,
                            "updatedAtMs" to nowMs
                        )
                    )
                    if (prevClean.isNotEmpty() && prevClean != cleanUser) {
                        val oldRef = db.collection("usernames").document(prevClean)
                        val oldSnap = tx.get(oldRef)
                        if (oldSnap.exists() && oldSnap.getString("uid") == user.uid) {
                            tx.delete(oldRef)
                        }
                    }
                    val safeGoalHours = dailyGoalHours.coerceIn(1, 20)
                    val userDocRef = db.collection("users").document(user.uid)
                    val profileRef = userDocRef
                        .collection("studyflow")
                        .document("profile")
                    tx.set(
                        userDocRef,
                        hashMapOf(
                            "dailyGoalHours" to safeGoalHours,
                            "dailyTargetHours" to safeGoalHours.toDouble(),
                            "dailyGoalMinutes" to (safeGoalHours * 60),
                            "dailyTargetUpdatedAtMs" to nowMs,
                            "updatedAtMs" to nowMs
                        ),
                        SetOptions.merge()
                    )
                    tx.set(
                        profileRef,
                        hashMapOf(
                            "uid" to user.uid,
                            "displayName" to cleanName,
                            "username" to cleanUser,
                            "gender" to gender,
                            "studyTrack" to studyTrack,
                            "dailyGoalHours" to safeGoalHours,
                            "dailyTargetHours" to safeGoalHours.toDouble(),
                            "dailyGoalMinutes" to (safeGoalHours * 60),
                            "dailyTargetUpdatedAtMs" to nowMs,
                            "profileCompleted" to true,
                            "updatedAtMs" to nowMs
                        ),
                        SetOptions.merge()
                    )
                    cleanUser
                }.awaitTask()
            }
            runCatching {
                val req = UserProfileChangeRequest.Builder().setDisplayName(cleanName).build()
                withContext(Dispatchers.IO) { user.updateProfile(req).awaitTask() }
            }
            _accountState.update {
                it.copy(
                    displayName = cleanName,
                    statusMessage = "Profile ready, @$cleanUser!"
                )
            }
            Result.success(cleanUser)
        } catch (e: Throwable) {
            val msg = e.localizedMessage?.takeIf { it.isNotBlank() } ?: "Could not save profile right now."
            Result.failure(IllegalStateException(msg))
        }
    }

    /** Clears transient status message after displaying in a toast/snackbar. */
    fun clearStatusMessage() {
        _accountState.update { it.copy(statusMessage = null) }
    }

    private var lastLeaderboardPresenceMs: Long = 0L
    private var lastLeaderboardStudying: Boolean? = null
    private var lastRoomPresenceMs: Long = 0L
    private var lastRoomStudying: Boolean? = null
    @Volatile
    private var lastReactionSentMs: Long = 0L

    private fun resetSocialPresenceCache() {
        lastLeaderboardPresenceMs = 0L
        lastLeaderboardStudying = null
        lastRoomPresenceMs = 0L
        lastRoomStudying = null
        lastReactionSentMs = 0L
    }

    /**
     * Publishes the signed-in user's public summary to `leaderboard/{uid}`.
     * Throttled to once every 60 seconds unless studying state changed or [force] is true.
     */
    suspend fun publishLeaderboardSummary(
        username: String,
        examTag: String,
        todayMinutes: Int,
        weekMinutes: Int,
        streakDays: Int,
        isStudying: Boolean,
        force: Boolean = false
    ): Result<Unit> {
        val user = currentFirebaseUser() ?: return Result.failure(IllegalStateException("Not signed in"))
        val db = firestoreDb() ?: return Result.failure(IllegalStateException(UNAVAILABLE_MESSAGE))
        val nowMs = System.currentTimeMillis()
        val stateChanged = lastLeaderboardStudying != isStudying
        if (!force && !stateChanged && (nowMs - lastLeaderboardPresenceMs) < PRESENCE_THROTTLE_MS) {
            return Result.success(Unit)
        }
        return try {
            val displayName = user.displayName?.takeIf { it.isNotBlank() }
                ?: user.email?.substringBefore("@")
                ?: "Scholar"
            val payload = hashMapOf<String, Any>(
                "uid" to user.uid,
                "username" to normalizeUsername(username),
                "displayName" to displayName,
                "examTag" to examTag.trim().uppercase(Locale.ROOT).take(24),
                "todayMinutes" to todayMinutes.coerceIn(0, 1440),
                "weekMinutes" to weekMinutes.coerceIn(0, 10080),
                "streakDays" to streakDays.coerceIn(0, 3650),
                "dayKey" to LeaderboardClock.dayKeyUtc(nowMs),
                "weekKey" to LeaderboardClock.weekKeyUtc(nowMs),
                "isStudying" to isStudying,
                "updatedAt" to nowMs
            )
            withContext(Dispatchers.IO) {
                db.collection("leaderboard")
                    .document(user.uid)
                    .set(payload, SetOptions.merge())
                    .awaitTask()
            }
            lastLeaderboardPresenceMs = nowMs
            lastLeaderboardStudying = isStudying
            Result.success(Unit)
        } catch (e: Throwable) {
            Result.failure(e)
        }
    }

    private fun parseLeaderboardDoc(doc: DocumentSnapshot, nowMs: Long): LeaderboardEntry {
        val uid = doc.getString("uid") ?: doc.id
        val dName = doc.getString("displayName")?.takeIf { it.isNotBlank() } ?: "Scholar"
        val raw = LeaderboardEntry(
            uid = uid,
            username = doc.getString("username").orEmpty(),
            displayName = dName,
            examTag = doc.getString("examTag").orEmpty(),
            todayMinutes = (doc.getLong("todayMinutes") ?: 0L).toInt().coerceAtLeast(0),
            weekMinutes = (doc.getLong("weekMinutes") ?: 0L).toInt().coerceAtLeast(0),
            streakDays = (doc.getLong("streakDays") ?: 0L).toInt().coerceAtLeast(0),
            isStudying = doc.getBoolean("isStudying") ?: false,
            updatedAtMs = doc.getLong("updatedAt") ?: 0L,
            dayKey = doc.getString("dayKey").orEmpty(),
            weekKey = doc.getString("weekKey").orEmpty()
        )
        return LeaderboardClock.expireStaleScores(raw, nowMs)
    }

    /**
     * Queries Today's leaderboard ranking separately using the canonical UTC day key.
     */
    suspend fun fetchTodayLeaderboard(limit: Long = 50L): Result<List<LeaderboardEntry>> {
        val db = firestoreDb() ?: return Result.failure(IllegalStateException(UNAVAILABLE_MESSAGE))
        val nowMs = System.currentTimeMillis()
        val todayUtc = LeaderboardClock.dayKeyUtc(nowMs)
        return try {
            val snap = withContext(Dispatchers.IO) {
                try {
                    db.collection("leaderboard")
                        .whereEqualTo("dayKey", todayUtc)
                        .orderBy("todayMinutes", Query.Direction.DESCENDING)
                        .limit(limit)
                        .get()
                        .awaitTask()
                } catch (_: Throwable) {
                    // Safe fallback if composite index (dayKey, todayMinutes) is still building
                    db.collection("leaderboard")
                        .whereEqualTo("dayKey", todayUtc)
                        .limit((limit * 2L).coerceAtMost(200L))
                        .get()
                        .awaitTask()
                }
            }
            val list = LeaderboardClock.sortTodayRanking(
                entries = snap.documents.map { parseLeaderboardDoc(it, nowMs) },
                nowMs = nowMs
            ).take(limit.toInt())
            Result.success(list)
        } catch (e: Throwable) {
            Result.failure(e)
        }
    }

    /**
     * Queries this Week's leaderboard ranking separately using the canonical UTC ISO week key.
     */
    suspend fun fetchWeekLeaderboard(limit: Long = 50L): Result<List<LeaderboardEntry>> {
        val db = firestoreDb() ?: return Result.failure(IllegalStateException(UNAVAILABLE_MESSAGE))
        val nowMs = System.currentTimeMillis()
        val weekUtc = LeaderboardClock.weekKeyUtc(nowMs)
        return try {
            val snap = withContext(Dispatchers.IO) {
                try {
                    db.collection("leaderboard")
                        .whereEqualTo("weekKey", weekUtc)
                        .orderBy("weekMinutes", Query.Direction.DESCENDING)
                        .limit(limit)
                        .get()
                        .awaitTask()
                } catch (_: Throwable) {
                    // Safe fallback if composite index (weekKey, weekMinutes) is still building
                    db.collection("leaderboard")
                        .whereEqualTo("weekKey", weekUtc)
                        .limit((limit * 2L).coerceAtMost(200L))
                        .get()
                        .awaitTask()
                }
            }
            val list = LeaderboardClock.sortWeekRanking(
                entries = snap.documents.map { parseLeaderboardDoc(it, nowMs) },
                nowMs = nowMs
            ).take(limit.toInt())
            Result.success(list)
        } catch (e: Throwable) {
            Result.failure(e)
        }
    }

    /**
     * Fetches Today and Week rankings separately and merges unique entries with stale scores expired.
     */
    suspend fun fetchLeaderboard(limit: Long = 50L): Result<List<LeaderboardEntry>> {
        val todayRes = fetchTodayLeaderboard(limit)
        val weekRes = fetchWeekLeaderboard(limit)
        if (todayRes.isFailure && weekRes.isFailure) {
            return Result.failure(weekRes.exceptionOrNull() ?: todayRes.exceptionOrNull() ?: IllegalStateException(UNAVAILABLE_MESSAGE))
        }
        val merged = linkedMapOf<String, LeaderboardEntry>()
        weekRes.getOrNull().orEmpty().forEach { merged[it.uid] = it }
        todayRes.getOrNull().orEmpty().forEach { entry ->
            val existing = merged[entry.uid]
            merged[entry.uid] = if (existing == null) {
                entry
            } else {
                existing.copy(
                    todayMinutes = maxOf(existing.todayMinutes, entry.todayMinutes),
                    weekMinutes = maxOf(existing.weekMinutes, entry.weekMinutes),
                    dayKey = entry.dayKey.ifBlank { existing.dayKey },
                    weekKey = existing.weekKey.ifBlank { entry.weekKey }
                )
            }
        }
        return Result.success(merged.values.toList())
    }

    private fun generateRoomCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ"
        val rng = Random()
        return buildString(4) {
            repeat(4) { append(chars[rng.nextInt(chars.length)]) }
        }
    }

    /**
     * Creates a Public (50..1000 members, default 250) or Private (2..100 members) silent Study Room
     * at `rooms/{roomId}` with a unique 4-letter uppercase join code.
     */
    suspend fun createStudyRoom(
        config: RoomCreateConfig,
        username: String,
        weekMinutes: Int,
        todayMinutes: Int = 0,
        streakDays: Int,
        isStudying: Boolean
    ): Result<StudyRoom> {
        val user = currentFirebaseUser()
            ?: return Result.failure(IllegalStateException("Sign in first to create a Focus Room."))
        val db = firestoreDb()
            ?: return Result.failure(IllegalStateException(UNAVAILABLE_MESSAGE))

        return try {
            val cleanName = config.name.trim().ifBlank { "Focus Room" }.take(36)
            val cleanTag = config.subjectTag.trim().ifBlank { "Silent Focus" }.take(20)
            val maxCapacity = if (config.isPublic) {
                config.maxCapacity.coerceIn(50, 1000)
            } else {
                config.maxCapacity.coerceIn(2, 100)
            }
            val displayName = user.displayName?.takeIf { it.isNotBlank() }
                ?: user.email?.substringBefore("@")
                ?: "Scholar"
            val nowMs = System.currentTimeMillis()
            val member = hashMapOf<String, Any>(
                "uid" to user.uid,
                "username" to normalizeUsername(username),
                "displayName" to displayName,
                "weekMinutes" to weekMinutes.coerceAtLeast(0),
                "todayMinutes" to todayMinutes.coerceAtLeast(0),
                "streakDays" to streakDays.coerceAtLeast(0),
                "isStudying" to isStudying,
                "updatedAtMs" to nowMs,
                "joinedAtMs" to nowMs
            )

            var chosenCode = generateRoomCode()
            withContext(Dispatchers.IO) {
                for (attempt in 0 until 8) {
                    val candidate = if (attempt == 0) chosenCode else generateRoomCode()
                    val ref = db.collection(ROOMS_COLLECTION).document(candidate)
                    val exists = ref.get().awaitTask().exists()
                    if (!exists) {
                        chosenCode = candidate
                        val payload = hashMapOf<String, Any>(
                            "roomId" to candidate,
                            "code" to candidate,
                            "name" to cleanName,
                            "subjectTag" to cleanTag,
                            "description" to "Silent ${if (config.isPublic) "public" else "private"} room · $cleanTag",
                            "hostUid" to user.uid,
                            "adminUid" to user.uid,
                            "isPublic" to config.isPublic,
                            "isPinnedGlobal" to false,
                            "maxCapacity" to maxCapacity,
                            "companionsEnabled" to config.companionsEnabled,
                            "createdAtMs" to nowMs,
                            "memberUids" to listOf(user.uid),
                            "members" to hashMapOf(user.uid to member)
                        )
                        ref.set(payload).awaitTask()
                        break
                    }
                }
            }

            lastRoomPresenceMs = nowMs
            lastRoomStudying = isStudying
            Result.success(
                StudyRoom(
                    code = chosenCode,
                    roomId = chosenCode,
                    name = cleanName,
                    hostUid = user.uid,
                    subjectTag = cleanTag,
                    maxCapacity = maxCapacity,
                    companionsEnabled = config.companionsEnabled,
                    isPinnedGlobal = false,
                    description = "Silent ${if (config.isPublic) "public" else "private"} room · $cleanTag",
                    members = listOf(
                        StudyRoomMember(
                            uid = user.uid,
                            username = normalizeUsername(username),
                            displayName = displayName,
                            weekMinutes = weekMinutes.coerceAtLeast(0),
                            todayMinutes = todayMinutes.coerceAtLeast(0),
                            streakDays = streakDays.coerceAtLeast(0),
                            isStudying = isStudying,
                            updatedAtMs = nowMs
                        )
                    ),
                    createdAtMs = nowMs,
                    isPublic = config.isPublic
                )
            )
        } catch (e: Throwable) {
            val msg = e.localizedMessage?.takeIf { it.isNotBlank() } ?: "Could not create room right now."
            Result.failure(IllegalStateException(msg))
        }
    }

    /** Overload kept for backwards compatibility with older callers. */
    suspend fun createStudyRoom(
        roomName: String,
        username: String,
        weekMinutes: Int,
        todayMinutes: Int = 0,
        streakDays: Int,
        isStudying: Boolean
    ): Result<StudyRoom> = createStudyRoom(
        config = RoomCreateConfig(name = roomName, isPublic = false, maxCapacity = DEFAULT_PRIVATE_CAPACITY, companionsEnabled = false),
        username = username,
        weekMinutes = weekMinutes,
        todayMinutes = todayMinutes,
        streakDays = streakDays,
        isStudying = isStudying
    )

    /**
     * Joins (or creates on first visitor) one of the curated public Focus Rooms (including pinned `Global Focus Hall`).
     */
    suspend fun joinOrCreatePublicRoom(
        spec: CuratedFocusRoomSpec,
        username: String,
        weekMinutes: Int,
        todayMinutes: Int,
        streakDays: Int,
        isStudying: Boolean
    ): Result<StudyRoom> {
        val user = currentFirebaseUser()
            ?: return Result.failure(IllegalStateException("Sign in first to join a Focus Room."))
        val db = firestoreDb()
            ?: return Result.failure(IllegalStateException(UNAVAILABLE_MESSAGE))

        return try {
            val displayName = user.displayName?.takeIf { it.isNotBlank() }
                ?: user.email?.substringBefore("@")
                ?: "Scholar"
            val nowMs = System.currentTimeMillis()
            val cleanUsername = normalizeUsername(username)
            val member = hashMapOf<String, Any>(
                "uid" to user.uid,
                "username" to cleanUsername,
                "displayName" to displayName,
                "weekMinutes" to weekMinutes.coerceAtLeast(0),
                "todayMinutes" to todayMinutes.coerceAtLeast(0),
                "streakDays" to streakDays.coerceAtLeast(0),
                "isStudying" to isStudying,
                "updatedAtMs" to nowMs,
                "joinedAtMs" to nowMs
            )
            val roomCode = spec.code.trim().uppercase(Locale.ROOT)
            val ref = db.collection(ROOMS_COLLECTION).document(roomCode)

            val buildInitialPayload = { hostId: String ->
                hashMapOf<String, Any>(
                    "roomId" to roomCode,
                    "code" to roomCode,
                    "name" to spec.name,
                    "subjectTag" to spec.tag,
                    "description" to spec.subtitle,
                    "hostUid" to hostId,
                    "adminUid" to hostId,
                    "isPublic" to true,
                    "isPinnedGlobal" to spec.isPinnedGlobal,
                    "maxCapacity" to spec.defaultCapacity,
                    "companionsEnabled" to true,
                    "createdAtMs" to nowMs,
                    "memberUids" to listOf(user.uid),
                    "members" to hashMapOf(user.uid to member)
                )
            }

            withContext(Dispatchers.IO) {
                try {
                    db.runTransaction { tx ->
                        val snap = tx.get(ref)
                        if (!snap.exists()) {
                            tx.set(ref, buildInitialPayload("studyflow_public"))
                        } else {
                            val maxCap = (snap.getLong("maxCapacity")?.toInt() ?: spec.defaultCapacity).coerceIn(50, 1000)
                            val currentUids = (snap.get("memberUids") as? List<*>)
                                ?.filterIsInstance<String>()
                                .orEmpty()
                                .toMutableList()
                            if (!currentUids.contains(user.uid)) {
                                if (currentUids.size >= maxCap) {
                                    throw IllegalStateException("This Focus Room is full ($maxCap members max).")
                                }
                                currentUids.add(user.uid)
                            }
                            if (snap.get("members") is Map<*, *>) {
                                tx.update(
                                    ref,
                                    mapOf(
                                        "memberUids" to currentUids,
                                        "members.${user.uid}" to member
                                    )
                                )
                            } else {
                                tx.set(
                                    ref,
                                    hashMapOf(
                                        "memberUids" to currentUids,
                                        "members" to hashMapOf(user.uid to member)
                                    ),
                                    SetOptions.merge()
                                )
                            }
                        }
                    }.awaitTask()
                } catch (txErr: Throwable) {
                    val txMsg = txErr.localizedMessage.orEmpty().lowercase(Locale.ROOT)
                    if (txMsg.contains("full")) {
                        throw txErr
                    }
                    // Fallback: never bypass room capacity with blind arrayUnion.
                    val existingSnap = runCatching { ref.get().awaitTask() }.getOrNull()
                    if (existingSnap == null || !existingSnap.exists()) {
                        ref.set(buildInitialPayload(user.uid), SetOptions.merge()).awaitTask()
                    } else {
                        val maxCap = (existingSnap.getLong("maxCapacity")?.toInt() ?: spec.defaultCapacity).coerceIn(50, 1000)
                        val currentUids = (existingSnap.get("memberUids") as? List<*>)
                            ?.filterIsInstance<String>()
                            .orEmpty()
                        if (currentUids.contains(user.uid)) {
                            // Already a member — update own presence only
                            ref.update("members.${user.uid}", member).awaitTask()
                        } else if (currentUids.size >= maxCap) {
                            throw IllegalStateException("This Focus Room is full ($maxCap members max).")
                        } else {
                            // Re-run capacity check in a strict transaction instead of blind arrayUnion
                            db.runTransaction { retryTx ->
                                val snap2 = retryTx.get(ref)
                                val cap2 = (snap2.getLong("maxCapacity")?.toInt() ?: spec.defaultCapacity).coerceIn(50, 1000)
                                val uids2 = (snap2.get("memberUids") as? List<*>)
                                    ?.filterIsInstance<String>()
                                    .orEmpty()
                                    .toMutableList()
                                if (!uids2.contains(user.uid)) {
                                    if (uids2.size >= cap2) {
                                        throw IllegalStateException("This Focus Room is full ($cap2 members max).")
                                    }
                                    uids2.add(user.uid)
                                }
                                retryTx.update(
                                    ref,
                                    mapOf(
                                        "memberUids" to uids2,
                                        "members.${user.uid}" to member
                                    )
                                )
                            }.awaitTask()
                        }
                    }
                }
            }
            lastRoomPresenceMs = nowMs
            lastRoomStudying = isStudying
            val loaded = fetchStudyRoom(roomCode).getOrNull() ?: StudyRoom(
                code = roomCode,
                roomId = roomCode,
                name = spec.name,
                hostUid = "studyflow_public",
                subjectTag = spec.tag,
                description = spec.subtitle,
                maxCapacity = spec.defaultCapacity,
                companionsEnabled = true,
                isPinnedGlobal = spec.isPinnedGlobal,
                isPublic = true,
                createdAtMs = nowMs,
                members = listOf(
                    StudyRoomMember(
                        uid = user.uid,
                        username = cleanUsername,
                        displayName = displayName,
                        weekMinutes = weekMinutes.coerceAtLeast(0),
                        todayMinutes = todayMinutes.coerceAtLeast(0),
                        streakDays = streakDays.coerceAtLeast(0),
                        isStudying = isStudying,
                        updatedAtMs = nowMs
                    )
                )
            )
            Result.success(loaded)
        } catch (e: Throwable) {
            Result.failure(IllegalStateException(formatRoomError(e, "Could not join Focus Room right now.")))
        }
    }

    /**
     * Fetches the Public Room Directory: pinned `Global Focus Hall` + curated halls + user-created public rooms.
     */
    suspend fun fetchPublicRoomsDirectory(): List<PublicRoomDirectoryItem> {
        val db = firestoreDb()
        val staleCutoffMs = System.currentTimeMillis() - 20L * 60L * 1000L
        val defaultsByCode = CuratedFocusRooms.ALL.associateBy { it.code }
        val resultMap = linkedMapOf<String, PublicRoomDirectoryItem>()

        // Always seed curated halls first so Global Focus Hall stays pinned even offline.
        for (spec in CuratedFocusRooms.ALL) {
            resultMap[spec.code] = PublicRoomDirectoryItem(
                roomId = spec.code,
                code = spec.code,
                name = spec.name,
                description = spec.subtitle,
                subjectTag = spec.tag,
                maxCapacity = spec.defaultCapacity,
                realMemberCount = 0,
                realFocusingCount = 0,
                companionsEnabled = true,
                isPinnedGlobal = spec.isPinnedGlobal,
                isCustom = false
            )
        }
        if (db == null) return resultMap.values.toList()

        return try {
            withContext(Dispatchers.IO) {
                val snap = db.collection(ROOMS_COLLECTION)
                    .whereEqualTo("isPublic", true)
                    .limit(40)
                    .get()
                    .awaitTask()
                for (doc in snap.documents) {
                    val roomId = doc.getString("roomId")?.takeIf { it.isNotBlank() } ?: doc.id
                    val code = doc.getString("code")?.takeIf { it.isNotBlank() } ?: roomId
                    val spec = defaultsByCode[roomId.uppercase(Locale.ROOT)]
                    val membersMap = doc.get("members") as? Map<*, *> ?: emptyMap<Any?, Any?>()
                    val focusing = membersMap.values.count { rawData ->
                        val data = rawData as? Map<*, *> ?: return@count false
                        val studying = (data["isStudying"] as? Boolean) ?: false
                        val updated = (data["updatedAtMs"] as? Number)?.toLong() ?: 0L
                        studying && (updated == 0L || updated >= staleCutoffMs)
                    }
                    val item = PublicRoomDirectoryItem(
                        roomId = roomId.uppercase(Locale.ROOT),
                        code = code.uppercase(Locale.ROOT),
                        name = doc.getString("name")?.takeIf { it.isNotBlank() } ?: (spec?.name ?: "Focus Room"),
                        description = doc.getString("description").orEmpty().ifBlank { spec?.subtitle.orEmpty() },
                        subjectTag = doc.getString("subjectTag")?.takeIf { it.isNotBlank() } ?: (spec?.tag ?: "Silent Focus"),
                        maxCapacity = (doc.getLong("maxCapacity")?.toInt() ?: spec?.defaultCapacity ?: DEFAULT_PUBLIC_CAPACITY).coerceIn(50, 1000),
                        realMemberCount = membersMap.size,
                        realFocusingCount = focusing,
                        companionsEnabled = doc.getBoolean("companionsEnabled") ?: true,
                        isPinnedGlobal = (doc.getBoolean("isPinnedGlobal") ?: false) || spec?.isPinnedGlobal == true,
                        isCustom = spec == null
                    )
                    resultMap[item.roomId] = item
                }
                resultMap.values.sortedWith(
                    compareByDescending<PublicRoomDirectoryItem> { it.isPinnedGlobal }
                        .thenByDescending { it.realFocusingCount }
                        .thenBy { it.name.lowercase(Locale.ROOT) }
                )
            }
        } catch (_: Throwable) {
            resultMap.values.toList()
        }
    }

    /**
     * Fetches lightweight live headcount & currently-focusing count for each curated public room.
     * Map value is Pair(totalMembers, focusingNowCount).
     */
    suspend fun fetchPublicRoomCounts(
        specs: List<CuratedFocusRoomSpec> = CuratedFocusRooms.ALL
    ): Map<String, Pair<Int, Int>> {
        val dir = fetchPublicRoomsDirectory()
        return buildMap {
            for (item in dir) {
                put(item.code, item.realMemberCount to item.realFocusingCount)
            }
            for (spec in specs) {
                if (!containsKey(spec.code)) put(spec.code, 0 to 0)
            }
        }
    }

    /**
     * Joins an existing room by 4-letter join code, roomId, or legacy 6-char code.
     */
    suspend fun joinStudyRoom(
        rawCode: String,
        username: String,
        weekMinutes: Int,
        todayMinutes: Int = 0,
        streakDays: Int,
        isStudying: Boolean
    ): Result<StudyRoom> {
        val code = rawCode.trim().uppercase(Locale.ROOT)
        CuratedFocusRooms.specForCode(code)?.let { pub ->
            return joinOrCreatePublicRoom(pub, username, weekMinutes, todayMinutes, streakDays, isStudying)
        }
        if (code.length !in 4..12) {
            return Result.failure(IllegalArgumentException("Enter a valid 4-letter room code."))
        }
        val user = currentFirebaseUser()
            ?: return Result.failure(IllegalStateException("Sign in first to join a Focus Room."))
        val db = firestoreDb()
            ?: return Result.failure(IllegalStateException(UNAVAILABLE_MESSAGE))

        return try {
            val displayName = user.displayName?.takeIf { it.isNotBlank() }
                ?: user.email?.substringBefore("@")
                ?: "Scholar"
            val nowMs = System.currentTimeMillis()
            val member = hashMapOf<String, Any>(
                "uid" to user.uid,
                "username" to normalizeUsername(username),
                "displayName" to displayName,
                "weekMinutes" to weekMinutes.coerceAtLeast(0),
                "todayMinutes" to todayMinutes.coerceAtLeast(0),
                "streakDays" to streakDays.coerceAtLeast(0),
                "isStudying" to isStudying,
                "updatedAtMs" to nowMs,
                "joinedAtMs" to nowMs
            )

            val resolvedTarget = withContext(Dispatchers.IO) {
                // 1. Direct lookup in rooms/{code}
                val directRef = db.collection(ROOMS_COLLECTION).document(code)
                val directExists = runCatching { directRef.get().awaitTask().exists() }.getOrDefault(false)
                if (directExists) {
                    return@withContext ROOMS_COLLECTION to code
                }
                // 2. Lookup by regenerated 4-letter join code field (gracefully skip if list rule is restricted)
                val byCode = runCatching {
                    db.collection(ROOMS_COLLECTION)
                        .whereEqualTo("code", code)
                        .limit(1)
                        .get()
                        .awaitTask()
                }.getOrNull()
                if (byCode != null && !byCode.isEmpty) {
                    return@withContext ROOMS_COLLECTION to byCode.documents.first().id
                }
                // 3. Fallback lookup in legacy studyRooms/{code}
                val legacyRef = db.collection("studyRooms").document(code)
                val legacyExists = runCatching { legacyRef.get().awaitTask().exists() }.getOrDefault(false)
                if (legacyExists) {
                    return@withContext "studyRooms" to code
                }
                throw IllegalStateException("No Focus Room found with code $code.")
            }

            val (collectionName, targetDocId) = resolvedTarget
            val targetRef = db.collection(collectionName).document(targetDocId)
            val parsedRoom = withContext(Dispatchers.IO) {
                try {
                    db.runTransaction { tx ->
                        val snap = tx.get(targetRef)
                        if (!snap.exists()) {
                            throw IllegalStateException("No Focus Room found with code $code.")
                        }
                        val isPublic = snap.getBoolean("isPublic") ?: false
                        val defaultCap = if (isPublic) DEFAULT_PUBLIC_CAPACITY else DEFAULT_PRIVATE_CAPACITY
                        val maxSize = (snap.getLong("maxCapacity")?.toInt() ?: defaultCap).let {
                            if (isPublic) it.coerceIn(50, 1000) else it.coerceIn(2, 100)
                        }
                        val currentUids = (snap.get("memberUids") as? List<*>)
                            ?.filterIsInstance<String>()
                            .orEmpty()
                            .toMutableList()
                        if (!currentUids.contains(user.uid)) {
                            if (currentUids.size >= maxSize) {
                                throw IllegalStateException("This Focus Room is full ($maxSize members max).")
                            }
                            currentUids.add(user.uid)
                        }
                        if (snap.get("members") is Map<*, *>) {
                            tx.update(
                                targetRef,
                                mapOf(
                                    "memberUids" to currentUids,
                                    "members.${user.uid}" to member
                                )
                            )
                        } else {
                            tx.set(
                                targetRef,
                                hashMapOf(
                                    "memberUids" to currentUids,
                                    "members" to hashMapOf(user.uid to member)
                                ),
                                SetOptions.merge()
                            )
                        }
                        parseStudyRoomSnapshot(snap, targetDocId, user.uid)
                    }.awaitTask()
                } catch (txErr: Throwable) {
                    val msgLower = txErr.localizedMessage.orEmpty().lowercase(Locale.ROOT)
                    if (msgLower.contains("full") || msgLower.contains("no focus room found")) {
                        throw txErr
                    }
                    // Safe fallback: re-verify capacity strictly; never bypass maxCapacity with blind arrayUnion.
                    val checkSnap = targetRef.get().awaitTask()
                    if (!checkSnap.exists()) {
                        throw IllegalStateException("No Focus Room found with code $code.")
                    }
                    val isPublic = checkSnap.getBoolean("isPublic") ?: false
                    val defaultCap = if (isPublic) DEFAULT_PUBLIC_CAPACITY else DEFAULT_PRIVATE_CAPACITY
                    val maxSize = (checkSnap.getLong("maxCapacity")?.toInt() ?: defaultCap).let {
                        if (isPublic) it.coerceIn(50, 1000) else it.coerceIn(2, 100)
                    }
                    val existingUids = (checkSnap.get("memberUids") as? List<*>)
                        ?.filterIsInstance<String>()
                        .orEmpty()
                    if (existingUids.contains(user.uid)) {
                        targetRef.update("members.${user.uid}", member).awaitTask()
                        parseStudyRoomSnapshot(checkSnap, targetDocId, user.uid)
                    } else if (existingUids.size >= maxSize) {
                        throw IllegalStateException("This Focus Room is full ($maxSize members max).")
                    } else {
                        throw txErr
                    }
                }
            }

            lastRoomPresenceMs = nowMs
            lastRoomStudying = isStudying
            val loaded = fetchStudyRoom(targetDocId).getOrNull()
                ?: parsedRoom
                ?: throw IllegalStateException("Could not load Focus Room.")
            Result.success(loaded)
        } catch (e: Throwable) {
            Result.failure(IllegalStateException(formatRoomError(e, "Could not join room right now.")))
        }
    }

    private fun formatRoomError(error: Throwable, fallback: String): String {
        val raw = error.localizedMessage.orEmpty()
        val lower = raw.lowercase(Locale.ROOT)
        return when {
            lower.contains("permission_denied") || lower.contains("missing or insufficient permissions") ->
                "Room access blocked by server rules. Check Firebase Firestore rules for /rooms."
            lower.contains("unavailable") || lower.contains("offline") || lower.contains("unable to resolve") || lower.contains("network") ->
                "No internet connection. Connect and try joining the room again."
            raw.isNotBlank() -> raw
            else -> fallback
        }
    }

    /**
     * Fetches the latest state of a Focus Room from `rooms/{roomId}` (with legacy `studyRooms` fallback).
     */
    suspend fun fetchStudyRoom(roomIdOrCode: String): Result<StudyRoom?> {
        val clean = roomIdOrCode.trim().uppercase(Locale.ROOT)
        if (clean.isEmpty()) return Result.success(null)
        val db = firestoreDb() ?: return Result.failure(IllegalStateException(UNAVAILABLE_MESSAGE))
        val myUid = currentFirebaseUser()?.uid.orEmpty()

        return try {
            val snap = withContext(Dispatchers.IO) {
                val primary = db.collection(ROOMS_COLLECTION).document(clean).get().awaitTask()
                if (primary.exists()) primary
                else db.collection("studyRooms").document(clean).get().awaitTask()
            }
            if (!snap.exists()) return Result.success(null)
            Result.success(parseStudyRoomSnapshot(snap, clean, myUid))
        } catch (e: Throwable) {
            Result.failure(e)
        }
    }

    /**
     * Host/Admin settings update: rename, subject tag, max capacity, visibility, companions toggle,
     * and regenerating the 4-letter join code.
     */
    suspend fun updateRoomAdminSettings(
        roomId: String,
        update: RoomAdminUpdate
    ): Result<StudyRoom> {
        val user = currentFirebaseUser()
            ?: return Result.failure(IllegalStateException("Sign in first."))
        val db = firestoreDb() ?: return Result.failure(IllegalStateException(UNAVAILABLE_MESSAGE))
        val cleanId = roomId.trim().uppercase(Locale.ROOT)
        if (cleanId.isBlank()) return Result.failure(IllegalArgumentException("Invalid room."))

        return try {
            withContext(Dispatchers.IO) {
                val ref = db.collection(ROOMS_COLLECTION).document(cleanId)
                val snap = ref.get().awaitTask()
                if (!snap.exists()) throw IllegalStateException("Room no longer exists.")
                val hostUid = snap.getString("hostUid").orEmpty()
                if (hostUid != user.uid) {
                    throw IllegalStateException("Only the room admin can update settings.")
                }
                val nextPublic = update.isPublic ?: (snap.getBoolean("isPublic") ?: false)
                val updates = mutableMapOf<String, Any>()
                update.name?.trim()?.takeIf { it.isNotBlank() }?.let { updates["name"] = it.take(36) }
                update.subjectTag?.trim()?.takeIf { it.isNotBlank() }?.let { updates["subjectTag"] = it.take(20) }
                if (update.isPublic != null) {
                    updates["isPublic"] = nextPublic
                }
                update.maxCapacity?.let { cap ->
                    updates["maxCapacity"] = if (nextPublic) cap.coerceIn(50, 1000) else cap.coerceIn(2, 100)
                } ?: if (update.isPublic != null) {
                    val curCap = snap.getLong("maxCapacity")?.toInt() ?: DEFAULT_PRIVATE_CAPACITY
                    updates["maxCapacity"] = if (nextPublic) curCap.coerceIn(50, 1000) else curCap.coerceIn(2, 100)
                } else Unit
                update.companionsEnabled?.let { updates["companionsEnabled"] = it }
                if (update.regenerateCode) {
                    updates["code"] = generateRoomCode()
                }
                if (updates.isNotEmpty()) {
                    ref.update(updates).awaitTask()
                }
            }
            val refreshed = fetchStudyRoom(cleanId).getOrThrow()
                ?: throw IllegalStateException("Could not reload room.")
            Result.success(refreshed)
        } catch (e: Throwable) {
            val msg = e.localizedMessage?.takeIf { it.isNotBlank() } ?: "Could not update room settings."
            Result.failure(IllegalStateException(msg))
        }
    }

    /**
     * Host/Admin action: removes an inactive real member from the room.
     */
    suspend fun removeRoomMember(roomId: String, targetUid: String): Result<Unit> {
        val user = currentFirebaseUser()
            ?: return Result.failure(IllegalStateException("Sign in first."))
        if (targetUid == user.uid) {
            return Result.failure(IllegalArgumentException("Use Leave Room to exit."))
        }
        val db = firestoreDb() ?: return Result.failure(IllegalStateException(UNAVAILABLE_MESSAGE))
        val cleanId = roomId.trim().uppercase(Locale.ROOT)
        return try {
            withContext(Dispatchers.IO) {
                db.runTransaction { tx ->
                    val ref = db.collection(ROOMS_COLLECTION).document(cleanId)
                    val snap = tx.get(ref)
                    if (!snap.exists()) throw IllegalStateException("Room not found.")
                    if (snap.getString("hostUid").orEmpty() != user.uid) {
                        throw IllegalStateException("Only the room admin can remove members.")
                    }
                    @Suppress("UNCHECKED_CAST")
                    val currentUids = (snap.get("memberUids") as? List<String>).orEmpty().toMutableList()
                    currentUids.removeAll { it == targetUid }
                    tx.update(
                        ref,
                        mapOf(
                            "memberUids" to currentUids,
                            "members.$targetUid" to com.google.firebase.firestore.FieldValue.delete()
                        )
                    )
                }.awaitTask()
            }
            Result.success(Unit)
        } catch (e: Throwable) {
            val msg = e.localizedMessage?.takeIf { it.isNotBlank() } ?: "Could not remove member."
            Result.failure(IllegalStateException(msg))
        }
    }

    /**
     * Removes the signed-in user's uid from the room's `memberUids` list and `members` map.
     */
    suspend fun leaveStudyRoom(roomId: String): Result<Unit> {
        val user = currentFirebaseUser()
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val db = firestoreDb()
            ?: return Result.failure(IllegalStateException(UNAVAILABLE_MESSAGE))
        val cleanId = roomId.trim().uppercase(Locale.ROOT)
        if (cleanId.isBlank()) return Result.success(Unit)
        return try {
            withContext(Dispatchers.IO) {
                db.runTransaction { tx ->
                    val ref = db.collection(ROOMS_COLLECTION).document(cleanId)
                    val snap = tx.get(ref)
                    if (!snap.exists()) return@runTransaction
                    @Suppress("UNCHECKED_CAST")
                    val currentUids = (snap.get("memberUids") as? List<String>)
                        .orEmpty()
                        .toMutableList()
                    currentUids.removeAll { it == user.uid }
                    val updates = mutableMapOf<String, Any>(
                        "memberUids" to currentUids
                    )
                    if (snap.get("members") is Map<*, *>) {
                        updates["members.${user.uid}"] = com.google.firebase.firestore.FieldValue.delete()
                    }
                    tx.update(ref, updates)
                }.awaitTask()
            }
            lastRoomPresenceMs = 0L
            lastRoomStudying = null
            Result.success(Unit)
        } catch (e: Throwable) {
            val msg = e.localizedMessage?.takeIf { it.isNotBlank() } ?: "Could not leave room."
            Result.failure(IllegalStateException(msg))
        }
    }

    /**
     * Emits a lightweight silent 1-tap SVG reaction event (`Spark`, `Clap`, `Wave`) inside `rooms/{roomId}`
     * with a short cooldown to prevent spam (zero text chat).
     */
    suspend fun sendSilentReaction(
        roomId: String,
        reaction: RoomReactionType,
        fromUsername: String
    ): Result<RoomReactionEvent> {
        val user = currentFirebaseUser()
            ?: return Result.failure(IllegalStateException("Sign in first."))
        val db = firestoreDb() ?: return Result.failure(IllegalStateException(UNAVAILABLE_MESSAGE))
        val cleanId = roomId.trim().uppercase(Locale.ROOT)
        val nowMs = System.currentTimeMillis()
        if (nowMs - lastReactionSentMs < REACTION_COOLDOWN_MS) {
            return Result.failure(IllegalStateException("Wait a moment before reacting again."))
        }
        val displayName = user.displayName?.takeIf { it.isNotBlank() }
            ?: user.email?.substringBefore("@")
            ?: "Scholar"
        val senderLabel = if (fromUsername.isNotBlank()) "@${normalizeUsername(fromUsername)}" else displayName
        val eventId = "rx_${nowMs}_${user.uid.take(6)}"
        val event = RoomReactionEvent(
            id = eventId,
            roomCode = cleanId,
            senderUid = user.uid,
            senderLabel = senderLabel,
            type = reaction,
            createdAtMs = nowMs
        )
        return try {
            lastReactionSentMs = nowMs
            withContext(Dispatchers.IO) {
                db.collection(ROOMS_COLLECTION).document(cleanId).update(
                    mapOf(
                        "lastReaction" to hashMapOf(
                            "id" to eventId,
                            "senderUid" to user.uid,
                            "senderLabel" to senderLabel,
                            "type" to reaction.key,
                            "createdAtMs" to nowMs
                        )
                    )
                ).awaitTask()
            }
            Result.success(event)
        } catch (e: Throwable) {
            val msg = e.localizedMessage?.takeIf { it.isNotBlank() } ?: "Could not send reaction."
            Result.failure(IllegalStateException(msg))
        }
    }

    /**
     * Updates the current user's live status inside their active Focus Room.
     * Throttled to once every 60 seconds unless studying state changed or [force] is true.
     */
    suspend fun updateMyRoomMemberStatus(
        roomCode: String,
        username: String,
        weekMinutes: Int,
        todayMinutes: Int = 0,
        streakDays: Int,
        isStudying: Boolean,
        force: Boolean = false
    ): Result<Unit> {
        val clean = roomCode.trim().uppercase(Locale.ROOT)
        if (clean.length !in 4..12) return Result.success(Unit)
        val user = currentFirebaseUser() ?: return Result.failure(IllegalStateException("Not signed in"))
        val db = firestoreDb() ?: return Result.failure(IllegalStateException(UNAVAILABLE_MESSAGE))
        val nowMs = System.currentTimeMillis()
        val stateChanged = lastRoomStudying != isStudying
        if (!force && !stateChanged && (nowMs - lastRoomPresenceMs) < PRESENCE_THROTTLE_MS) {
            return Result.success(Unit)
        }
        return try {
            val displayName = user.displayName?.takeIf { it.isNotBlank() }
                ?: user.email?.substringBefore("@")
                ?: "Scholar"
            withContext(Dispatchers.IO) {
                db.collection(ROOMS_COLLECTION).document(clean).update(
                    mapOf(
                        "members.${user.uid}.uid" to user.uid,
                        "members.${user.uid}.username" to normalizeUsername(username),
                        "members.${user.uid}.displayName" to displayName,
                        "members.${user.uid}.weekMinutes" to weekMinutes.coerceAtLeast(0),
                        "members.${user.uid}.todayMinutes" to todayMinutes.coerceAtLeast(0),
                        "members.${user.uid}.streakDays" to streakDays.coerceAtLeast(0),
                        "members.${user.uid}.isStudying" to isStudying,
                        "members.${user.uid}.updatedAtMs" to nowMs
                    )
                ).awaitTask()
            }
            lastRoomPresenceMs = nowMs
            lastRoomStudying = isStudying
            Result.success(Unit)
        } catch (e: Throwable) {
            Result.failure(e)
        }
    }

    /**
     * Sends a supportive Focus Spark nudge to a member in the Focus Room (1 spark / 30 min cooldown).
     */
    suspend fun sendNudge(
        roomCode: String,
        targetUid: String,
        fromUsername: String
    ): Result<Unit> {
        val user = currentFirebaseUser()
            ?: return Result.failure(IllegalStateException("Sign in first to send a Focus Spark."))
        if (targetUid == user.uid) {
            return Result.failure(IllegalArgumentException("You cannot send a Focus Spark to yourself."))
        }
        if (targetUid.startsWith("companion_")) {
            return Result.success(Unit)
        }
        val db = firestoreDb() ?: return Result.failure(IllegalStateException(UNAVAILABLE_MESSAGE))
        val cleanRoom = roomCode.trim().uppercase(Locale.ROOT)
        val nowMs = System.currentTimeMillis()
        val cooldownMs = 30L * 60L * 1000L

        return try {
            withContext(Dispatchers.IO) {
                val roomRef = db.collection(ROOMS_COLLECTION).document(cleanRoom)
                val snap = roomRef.get().awaitTask()
                @Suppress("UNCHECKED_CAST")
                val nudgesMap = snap.get("nudges") as? Map<String, Any> ?: emptyMap()
                val key = "${user.uid}_${targetUid}"
                val prevMs = (nudgesMap[key] as? Number)?.toLong() ?: 0L
                if (nowMs - prevMs < cooldownMs) {
                    val minsLeft = ((cooldownMs - (nowMs - prevMs)) / 60_000L).coerceAtLeast(1L)
                    throw IllegalStateException("Wait ${minsLeft}m before sending another Focus Spark.")
                }

                val displayName = user.displayName?.takeIf { it.isNotBlank() }
                    ?: user.email?.substringBefore("@")
                    ?: "Friend"
                val senderLabel = if (fromUsername.isNotBlank()) "@${normalizeUsername(fromUsername)}" else displayName

                roomRef.update(mapOf("nudges.$key" to nowMs)).awaitTask()
                db.collection("users")
                    .document(targetUid)
                    .collection("studyflow")
                    .document("nudge")
                    .set(
                        hashMapOf(
                            "id" to "ndg_${nowMs}",
                            "fromUsername" to normalizeUsername(fromUsername),
                            "fromDisplayName" to displayName,
                            "message" to "$senderLabel sent you a Focus Spark — stay locked in!",
                            "createdAtMs" to nowMs
                        ),
                        SetOptions.merge()
                    )
                    .awaitTask()
            }
            Result.success(Unit)
        } catch (e: Throwable) {
            val msg = e.localizedMessage?.takeIf { it.isNotBlank() } ?: "Could not send Focus Spark right now."
            Result.failure(IllegalStateException(msg))
        }
    }

    /**
     * Fetches the latest supportive nudge sent by a friend (returns null if none).
     */
    suspend fun fetchIncomingNudge(): Result<IncomingNudge?> {
        val user = currentFirebaseUser() ?: return Result.success(null)
        val db = firestoreDb() ?: return Result.success(null)
        return try {
            val snap = withContext(Dispatchers.IO) {
                db.collection("users")
                    .document(user.uid)
                    .collection("studyflow")
                    .document("nudge")
                    .get()
                    .awaitTask()
            }
            if (!snap.exists()) return Result.success(null)
            val id = snap.getString("id") ?: return Result.success(null)
            val msg = snap.getString("message")?.takeIf { it.isNotBlank() } ?: return Result.success(null)
            Result.success(
                IncomingNudge(
                    id = id,
                    fromUsername = snap.getString("fromUsername").orEmpty(),
                    fromDisplayName = snap.getString("fromDisplayName").orEmpty(),
                    message = msg,
                    createdAtMs = snap.getLong("createdAtMs") ?: 0L
                )
            )
        } catch (_: Throwable) {
            Result.success(null)
        }
    }

    suspend fun clearIncomingNudge() {
        val user = currentFirebaseUser() ?: return
        val db = firestoreDb() ?: return
        runCatching {
            withContext(Dispatchers.IO) {
                db.collection("users")
                    .document(user.uid)
                    .collection("studyflow")
                    .document("nudge")
                    .delete()
                    .awaitTask()
            }
        }
    }

    private fun announcementPrefs() =
        appContext.getSharedPreferences(ANNOUNCEMENT_PREFS_NAME, Context.MODE_PRIVATE)

    fun getDismissedAnnouncementId(): String? = runCatching {
        announcementPrefs().getString(KEY_DISMISSED_ANNOUNCEMENT_ID, null)?.takeIf { it.isNotBlank() }
    }.getOrNull()

    fun isAnnouncementDismissed(id: String): Boolean {
        if (id.isBlank()) return true
        return getDismissedAnnouncementId() == id
    }

    fun dismissAnnouncement(id: String) {
        if (id.isBlank()) return
        runCatching {
            announcementPrefs()
                .edit()
                .putString(KEY_DISMISSED_ANNOUNCEMENT_ID, id.trim())
                .apply()
        }
    }

    /**
     * Lightweight single-document read for live remote announcements (`app_config/announcement`).
     * Returns null silently when disabled, already dismissed, missing, offline, or unconfigured.
     */
    suspend fun fetchRemoteAnnouncement(): RemoteAnnouncement? {
        if (!hasFirebaseApp()) return null
        val db = firestoreDb() ?: return null
        return try {
            val snap = withContext(Dispatchers.IO) {
                db.collection(APP_CONFIG_COLLECTION)
                    .document(ANNOUNCEMENT_DOC_ID)
                    .get()
                    .awaitTask()
            }
            if (!snap.exists()) return null
            val enabled = snap.getBoolean("enabled") ?: false
            if (!enabled) return null
            val id = snap.getString("id")?.trim().orEmpty()
            if (id.isBlank() || isAnnouncementDismissed(id)) return null
            val title = snap.getString("title")?.trim().orEmpty().take(120)
            val message = snap.getString("message")?.trim().orEmpty().take(360)
            if (title.isBlank() && message.isBlank()) return null
            val ctaText = snap.getString("ctaText")?.trim()?.takeIf { it.isNotBlank() }?.take(32)
            val actionRoute = snap.getString("actionRoute")?.trim()?.takeIf { it.isNotBlank() }?.take(48)
            RemoteAnnouncement(
                id = id,
                title = title.ifBlank { "Announcement" },
                message = message,
                ctaText = ctaText,
                actionRoute = actionRoute
            )
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            null
        }
    }

    /**
     * Dependency-free coroutine adapter for Google Play Services `Task<T>`.
     */
    private suspend fun <T> Task<T>.awaitTask(): T = suspendCancellableCoroutine { cont ->
        addOnSuccessListener { result ->
            if (cont.isActive) cont.resume(result)
        }
        addOnFailureListener { exc ->
            if (cont.isActive) cont.resumeWithException(exc)
        }
        addOnCanceledListener {
            cont.cancel()
        }
    }

    companion object {
        private const val SYNC_PREFS_NAME = "studyflow_cloud_sync_prefs"
        private const val ANNOUNCEMENT_PREFS_NAME = "studyflow_announcements_prefs"
        private const val KEY_DISMISSED_ANNOUNCEMENT_ID = "dismissed_announcement_id"
        private const val APP_CONFIG_COLLECTION = "app_config"
        private const val ANNOUNCEMENT_DOC_ID = "announcement"
        private const val KEY_LAST_SYNCED_PREFIX = "last_synced_ms_"
        private const val KEY_IS_SIGNED_IN = "is_signed_in"
        private const val KEY_LAST_SIGNED_IN_UID = "last_signed_in_uid"
        private const val KEY_DIRTY_UID = "dirty_for_uid"
        private const val KEY_LAST_LOCAL_MUTATION_MS = "last_local_mutation_ms"
        private const val ROOMS_COLLECTION = "rooms"
        private const val PRESENCE_THROTTLE_MS = 60_000L
        private const val REACTION_COOLDOWN_MS = 3_000L
        private const val DEFAULT_PUBLIC_CAPACITY = 250
        private const val DEFAULT_PRIVATE_CAPACITY = 20
        private const val MAX_PUBLIC_ROOM_MEMBERS = 1000
        private const val DEFAULT_WEB_CLIENT_ID =
            "606676904203-luibfh1cvtutci5flc3bpar3sf8d8pp6.apps.googleusercontent.com"
        const val UNAVAILABLE_MESSAGE =
            "Sign-in is temporarily unavailable. You can continue as Guest and sync later."
    }
}
