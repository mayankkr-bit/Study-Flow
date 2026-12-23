package com.mayank.studyflow.data

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.gms.tasks.Task
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings
import com.google.firebase.firestore.SetOptions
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
    val statusMessage: String? = null
)

data class RemoteSyncPayload(
    val stateJson: String?,
    val proUnlocked: Boolean,
    val updatedAtMs: Long
)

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

    @Volatile
    private var offlineCacheConfigured = false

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

    fun getLastSyncedAtMs(): Long = try {
        prefs.getLong(KEY_LAST_SYNCED_MS, 0L)
    } catch (_: Throwable) {
        try {
            prefs.edit().remove(KEY_LAST_SYNCED_MS).apply()
        } catch (_: Throwable) {
        }
        0L
    }

    private fun readInitialAccountState(): CloudAccountState {
        val configured = isFirebaseConfigured()
        val lastSynced = getLastSyncedAtMs()
        if (!configured) {
            return CloudAccountState(
                isConfigured = false,
                isSignedIn = false,
                lastSyncedAtMs = lastSynced
            )
        }
        val user = currentFirebaseUser()
        return userToAccountState(
            user = user,
            isConfigured = true,
            lastSyncedAtMs = lastSynced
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
        statusMessage = statusMessage
    )

    private fun isFirebaseConfigured(): Boolean = hasFirebaseApp() && getWebClientId() != null

    private fun getWebClientId(): String? {
        return try {
            val resId = appContext.resources.getIdentifier(
                "default_web_client_id",
                "string",
                appContext.packageName
            )
            if (resId == 0) return null
            appContext.getString(resId).trim().takeIf { it.isNotBlank() }
        } catch (_: Throwable) {
            null
        }
    }

    fun refreshSessionState() {
        val configured = isFirebaseConfigured()
        val lastSynced = getLastSyncedAtMs()
        if (!configured) {
            _accountState.update {
                it.copy(isConfigured = false, isSignedIn = false, isBusy = false)
            }
            return
        }
        val user = currentFirebaseUser()
        _accountState.update {
            userToAccountState(
                user = user,
                isConfigured = true,
                lastSyncedAtMs = lastSynced
            )
        }
    }

    /**
     * Launches Android Credential Manager Google Sign-In and exchanges the ID token with Firebase Auth.
     * Note: Must receive an Activity Context (not Application Context).
     */
    suspend fun signInWithGoogle(activityContext: Context): Result<FirebaseUser> {
        val hasApp = hasFirebaseApp()
        val webClientId = getWebClientId()
        if (!hasApp || webClientId == null) {
            val msg = UNAVAILABLE_MESSAGE
            _accountState.update { it.copy(isConfigured = false, isBusy = false, statusMessage = msg) }
            return Result.failure(IllegalStateException(msg))
        }

        _accountState.update { it.copy(isBusy = true, statusMessage = null) }

        return try {
            val credentialManager = CredentialManager.create(activityContext)
            val googleIdOption = GetGoogleIdOption.Builder()
                .setServerClientId(webClientId)
                .setFilterByAuthorizedAccounts(false)
                .setAutoSelectEnabled(false)
                .build()

            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()

            val response = credentialManager.getCredential(
                request = request,
                context = activityContext
            )

            val credential = response.credential
            if (credential !is CustomCredential ||
                credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                throw IllegalStateException("Unexpected credential type received")
            }

            val googleIdToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
            val firebaseCredential = GoogleAuthProvider.getCredential(googleIdToken, null)
            val authResult = withContext(Dispatchers.IO) {
                FirebaseAuth.getInstance().signInWithCredential(firebaseCredential).awaitTask()
            }
            val user = authResult.user ?: throw IllegalStateException("Google Sign-In returned no user")
            val lastSynced = getLastSyncedAtMs()
            _accountState.value = userToAccountState(
                user = user,
                isConfigured = true,
                lastSyncedAtMs = lastSynced,
                isBusy = false,
                statusMessage = "Signed in as ${user.displayName ?: user.email ?: "StudyFlow user"}"
            )
            Result.success(user)
        } catch (_: GetCredentialCancellationException) {
            _accountState.update { it.copy(isBusy = false, statusMessage = "Sign-in cancelled") }
            Result.failure(CancellationException("Sign-in cancelled"))
        } catch (_: NoCredentialException) {
            val msg = "No Google account found on this device"
            _accountState.update { it.copy(isBusy = false, statusMessage = msg) }
            Result.failure(IllegalStateException(msg))
        } catch (e: GoogleIdTokenParsingException) {
            val msg = "Invalid Google ID token: ${e.localizedMessage ?: "parsing error"}"
            _accountState.update { it.copy(isBusy = false, statusMessage = msg) }
            Result.failure(e)
        } catch (e: GetCredentialException) {
            val msg = e.localizedMessage?.takeIf { it.isNotBlank() } ?: "Google Sign-In failed"
            _accountState.update { it.copy(isBusy = false, statusMessage = msg) }
            Result.failure(e)
        } catch (e: Throwable) {
            val msg = e.localizedMessage?.takeIf { it.isNotBlank() } ?: "Network error during sign-in"
            _accountState.update { it.copy(isBusy = false, statusMessage = msg) }
            Result.failure(e)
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
            _accountState.value = userToAccountState(
                user = user,
                isConfigured = true,
                lastSyncedAtMs = getLastSyncedAtMs(),
                isBusy = false,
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
            runCatching {
                val profileUpdate = UserProfileChangeRequest.Builder()
                    .setDisplayName(cleanName)
                    .build()
                withContext(Dispatchers.IO) {
                    user.updateProfile(profileUpdate).awaitTask()
                }
            }
            _accountState.value = userToAccountState(
                user = user,
                isConfigured = true,
                lastSyncedAtMs = getLastSyncedAtMs(),
                isBusy = false,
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
        return try {
            withContext(Dispatchers.IO) {
                FirebaseAuth.getInstance().sendPasswordResetEmail(cleanEmail).awaitTask()
            }
            _accountState.update {
                it.copy(isBusy = false, statusMessage = "Password reset link sent to $cleanEmail")
            }
            Result.success(Unit)
        } catch (e: Throwable) {
            val msg = e.localizedMessage?.takeIf { it.isNotBlank() } ?: "Could not send reset link right now."
            _accountState.update { it.copy(isBusy = false, statusMessage = msg) }
            Result.failure(e)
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
        val configured = isFirebaseConfigured()
        _accountState.value = CloudAccountState(
            isConfigured = configured,
            isSignedIn = false,
            isBusy = false,
            lastSyncedAtMs = getLastSyncedAtMs(),
            statusMessage = "Signed out"
        )
    }

    /**
     * Pushes the full local state JSON snapshot to `users/{uid}/studyflow/state`.
     */
    suspend fun pushState(
        rawStateJson: String,
        proUnlocked: Boolean,
        silent: Boolean = false
    ): Result<Long> {
        if (!isFirebaseConfigured()) {
            return Result.failure(IllegalStateException(UNAVAILABLE_MESSAGE))
        }
        val user = currentFirebaseUser()
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val db = firestoreDb()
            ?: return Result.failure(IllegalStateException(UNAVAILABLE_MESSAGE))

        if (!silent) {
            _accountState.update { it.copy(isBusy = true, statusMessage = null) }
        }

        return try {
            val nowMs = System.currentTimeMillis()
            val docRef = db
                .collection("users")
                .document(user.uid)
                .collection("studyflow")
                .document("state")

            val payload = hashMapOf<String, Any>(
                "stateJson" to rawStateJson,
                "proUnlocked" to proUnlocked,
                "updatedAtMs" to nowMs,
                "platform" to "android",
                "email" to (user.email ?: "")
            )

            withContext(Dispatchers.IO) {
                docRef.set(payload, SetOptions.merge()).awaitTask()
            }

            prefs.edit().putLong(KEY_LAST_SYNCED_MS, nowMs).apply()
            _accountState.update {
                it.copy(
                    isBusy = false,
                    lastSyncedAtMs = nowMs,
                    statusMessage = if (silent) it.statusMessage else "Cloud backup complete"
                )
            }
            Result.success(nowMs)
        } catch (e: Throwable) {
            val msg = e.localizedMessage?.takeIf { it.isNotBlank() } ?: "Cloud sync failed"
            if (!silent) {
                _accountState.update { it.copy(isBusy = false, statusMessage = msg) }
            }
            Result.failure(e)
        }
    }

    /**
     * Pulls the cloud snapshot from `users/{uid}/studyflow/state`.
     */
    suspend fun pullState(): Result<RemoteSyncPayload?> {
        if (!isFirebaseConfigured()) {
            return Result.failure(IllegalStateException(UNAVAILABLE_MESSAGE))
        }
        val user = currentFirebaseUser()
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val db = firestoreDb()
            ?: return Result.failure(IllegalStateException(UNAVAILABLE_MESSAGE))

        _accountState.update { it.copy(isBusy = true, statusMessage = null) }

        return try {
            val docRef = db
                .collection("users")
                .document(user.uid)
                .collection("studyflow")
                .document("state")

            val snapshot = withContext(Dispatchers.IO) {
                docRef.get().awaitTask()
            }

            if (!snapshot.exists()) {
                _accountState.update { it.copy(isBusy = false) }
                return Result.success(null)
            }

            val remoteJson = snapshot.getString("stateJson")
            val remotePro = snapshot.getBoolean("proUnlocked") ?: false
            val updatedAtMs = snapshot.getLong("updatedAtMs") ?: System.currentTimeMillis()
            prefs.edit().putLong(KEY_LAST_SYNCED_MS, updatedAtMs).apply()
            _accountState.update {
                it.copy(
                    isBusy = false,
                    lastSyncedAtMs = updatedAtMs
                )
            }
            Result.success(
                RemoteSyncPayload(
                    stateJson = remoteJson,
                    proUnlocked = remotePro,
                    updatedAtMs = updatedAtMs
                )
            )
        } catch (e: Throwable) {
            val msg = e.localizedMessage?.takeIf { it.isNotBlank() } ?: "Unable to fetch cloud data"
            _accountState.update { it.copy(isBusy = false, statusMessage = msg) }
            Result.failure(e)
        }
    }

    /**
     * Permanently deletes the user's Firestore document (`users/{uid}/studyflow/state`)
     * and Firebase Auth user account (Play Store Account Deletion policy).
     */
    suspend fun deleteAccount(): Result<Unit> {
        val user = currentFirebaseUser()
            ?: return Result.failure(IllegalStateException("Not signed in"))
        _accountState.update { it.copy(isBusy = true, statusMessage = null) }

        return try {
            val db = firestoreDb()
            if (db != null) {
                try {
                    withContext(Dispatchers.IO) {
                        db.collection("users")
                            .document(user.uid)
                            .collection("studyflow")
                            .document("state")
                            .delete()
                            .awaitTask()
                    }
                } catch (_: Throwable) {
                    // Proceed with auth deletion even if remote document does not exist
                }
            }

            withContext(Dispatchers.IO) {
                user.delete().awaitTask()
            }

            try {
                CredentialManager.create(appContext).clearCredentialState(ClearCredentialStateRequest())
            } catch (_: Throwable) {
            }
            prefs.edit().clear().apply()
            _accountState.value = CloudAccountState(
                isConfigured = isFirebaseConfigured(),
                isSignedIn = false,
                isBusy = false,
                lastSyncedAtMs = 0L,
                statusMessage = "Account deleted"
            )
            Result.success(Unit)
        } catch (_: FirebaseAuthRecentLoginRequiredException) {
            val msg = "Please sign out, sign in again, then tap Delete Account to confirm."
            _accountState.update { it.copy(isBusy = false, statusMessage = msg) }
            Result.failure(IllegalStateException(msg))
        } catch (e: Throwable) {
            val msg = e.localizedMessage?.takeIf { it.isNotBlank() }
                ?: "Unable to delete account right now. Please try again."
            _accountState.update { it.copy(isBusy = false, statusMessage = msg) }
            Result.failure(e)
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
        private const val KEY_LAST_SYNCED_MS = "last_synced_at_ms"
        const val UNAVAILABLE_MESSAGE =
            "Sign-in is temporarily unavailable. You can continue as Guest and sync later."
    }
}
