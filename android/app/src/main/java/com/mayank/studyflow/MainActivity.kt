package com.mayank.studyflow

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.net.ConnectivityManager
import android.net.Network
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.common.api.ApiException
import com.google.firebase.firestore.ListenerRegistration
import com.mayank.studyflow.audio.StudyFlowAudioEngine
import com.mayank.studyflow.data.AmbientSound
import com.mayank.studyflow.data.BlockerStore
import com.mayank.studyflow.data.CloudSyncStatus
import com.mayank.studyflow.data.FirebaseSyncManager
import com.mayank.studyflow.data.LegacyGoogleSignInRequiredException
import com.mayank.studyflow.data.LivePresenceSnapshot
import com.mayank.studyflow.data.PublicRoomDirectoryItem
import com.mayank.studyflow.data.RemoteAnnouncement
import com.mayank.studyflow.data.RoomAdminUpdate
import com.mayank.studyflow.data.RoomCreateConfig
import com.mayank.studyflow.data.RoomReactionType
import com.mayank.studyflow.data.StudyFlowStateStore
import com.mayank.studyflow.data.StudyTab
import com.mayank.studyflow.data.TimerMode
import com.mayank.studyflow.data.XpCalculator
import com.mayank.studyflow.ui.StudyFlowAppRoot
import com.mayank.studyflow.ui.theme.appStringsFor
import com.mayank.studyflow.widgets.StudyFlowWidgetUpdater
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Calendar
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

/**
 * Pure Kotlin + Jetpack Compose MainActivity for StudyFlow (NO WebView).
 * Preserves existing com.mayank.studyflow identity, AdMob App/Rewarded IDs,
 * Notification/Reminder alarms, and PKCS12 Play Store signing configuration.
 */
class MainActivity : ComponentActivity() {

    private lateinit var stateStore: StudyFlowStateStore
    private lateinit var syncManager: FirebaseSyncManager
    private lateinit var adManager: AdManager
    private lateinit var audioEngine: StudyFlowAudioEngine
    private lateinit var updateChecker: AppUpdateChecker
    private lateinit var reviewManager: InAppReviewManager
    private var autoSyncJob: Job? = null
    private var dailyTargetSyncJob: Job? = null
    private var cloudSyncJob: Job? = null
    private var socialSyncJob: Job? = null
    private val authSyncMutex = Mutex()
    private val authEpoch = AtomicLong(0L)
    private val authTransitionInProgress = AtomicBoolean(false)
    private var networkCallback: ConnectivityManager.NetworkCallback? = null
    private var networkCallbackRegistered = false
    private var wasOffline = false
    private var adsReady by mutableStateOf(false)
    private var availableUpdate by mutableStateOf<AvailableUpdate?>(null)
    private var updateNotice by mutableStateOf<String?>(null)
    private var adNotice by mutableStateOf<String?>(null)
    @Volatile
    private var pendingAuthPreviousUid: String? = null
    @Volatile
    private var pendingAuthPreviousUid: String? = null
    private var publicRoomCounts by mutableStateOf<Map<String, Pair<Int, Int>>>(emptyMap())
    private var publicRoomDirectory by mutableStateOf<List<PublicRoomDirectoryItem>>(emptyList())
    private var requestedNotifAfterOnboarding = false
    private var leftAppAtMs: Long = 0L
    private var quickAddFocusTrigger by mutableIntStateOf(0)
    private var pendingShortcutAction: String? = null
    private var remoteAnnouncement by mutableStateOf<RemoteAnnouncement?>(null)
    private var pendingActionRoute by mutableStateOf<String?>(null)
    private var lastAnnouncementFetchMs: Long = 0L
    private var lastOnStartSyncElapsedMs: Long = 0L
    private var isInitialAuthRestoreRunning by mutableStateOf(false)
    private var floatingBuddyReceiverRegistered = false
    private val listenerLock = Any()
    @Volatile
    private var liveCounterListener: ListenerRegistration? = null
    @Volatile
    private var roomListener: ListenerRegistration? = null
    @Volatile
    private var observedRoomCode: String? = null

    private val floatingBuddyPauseReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (!::stateStore.isInitialized) return
            if (intent?.action == FloatingBuddyService.ACTION_TASKS_UPDATED) {
                stateStore.reloadTasksFromPrefs()
                flushCloudSyncNow()
                return
            }
            if (intent?.action != FloatingBuddyService.ACTION_TOGGLE_PAUSE) return
            val st = stateStore.uiState.value
            val t = st.timer
            if (t.strictModeEnabled && t.mode != TimerMode.BREAK) return
            if (t.isRunning) {
                stateStore.pauseTimer()
            } else {
                stateStore.startOrResumeTimer()
            }
            stateStore.flushSave()
            syncTimerForegroundService()
            val updated = stateStore.uiState.value
            val ut = updated.timer
            if (updated.personalization.floatingBuddyEnabled && PermissionsHelper.hasOverlay(this@MainActivity)) {
                FloatingBuddyService.startOrUpdate(
                    context = this@MainActivity,
                    isRunning = ut.isRunning,
                    isCountUp = ut.mode == TimerMode.COUNT_UP,
                    strictModeEnabled = ut.strictModeEnabled && ut.mode != TimerMode.BREAK,
                    totalSeconds = ut.activeTargetMinutes * 60,
                    remainingSeconds = ut.remainingSeconds,
                    elapsedSeconds = ut.elapsedSeconds,
                    endEpochMs = stateStore.getPersistedTimerEndEpochMs(),
                    startEpochMs = stateStore.getPersistedTimerStartEpochMs(),
                    skinId = updated.personalization.equippedSkinId,
                    isDark = updated.isDarkTheme,
                    keepWhenPaused = true
                )
            }
        }
    }

    private val legacyGoogleSignInLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            lifecycleScope.launch {
                @Suppress("DEPRECATION")
                val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
                try {
                    val account = task.getResult(ApiException::class.java)
                    val idToken = account?.idToken.orEmpty()
                    if (idToken.isBlank()) {
                        val msg = "Google Sign-In failed: Missing ID token from Google account."
                        syncManager.reportAuthError(msg)
                        showAuthFeedback(msg)
                    } else {
                        val authRes = syncManager.signInWithGoogleIdToken(idToken)
                        if (authRes.isSuccess) {
                            val newUid = authRes.getOrThrow().uid
                            val prevUid = pendingAuthPreviousUid
                            pendingAuthPreviousUid = null
                            handleAfterSignIn(newUid, previousUidOverride = prevUid)
                        } else {
                            pendingAuthPreviousUid = null
                            val msg = authRes.exceptionOrNull()?.localizedMessage
                                ?: "Google Sign-In failed. Please try again."
                            showAuthFeedback(msg)
                        }
                    }
                } catch (e: ApiException) {
                    pendingAuthPreviousUid = null
                    if (e.statusCode == 12501 || (result.resultCode == RESULT_CANCELED && e.statusCode == 0)) {
                        syncManager.clearAuthBusy("Google Sign-In was cancelled.")
                    } else {
                        val msg = syncManager.formatGoogleSignInError(e)
                        syncManager.reportAuthError(msg)
                        showAuthFeedback(msg)
                    }
                } catch (e: Throwable) {
                    pendingAuthPreviousUid = null
                    val msg = syncManager.formatGoogleSignInError(e)
                    syncManager.reportAuthError(msg)
                    showAuthFeedback(msg)
                }
            }
        }

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (::stateStore.isInitialized) {
                stateStore.setAlertsEnabled(granted)
            }
        }

    private val updateFlowLauncher =
        registerForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) {
            // Flexible updates run in background; completion is handled via InstallStateUpdatedListener
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        // Immediate native system splash hand-off into our Compose video/animated SplashScreen
        try {
            val systemSplash = installSplashScreen()
            systemSplash.setKeepOnScreenCondition { false }
        } catch (_: Throwable) {
        }

        super.onCreate(savedInstanceState)

        CrashDiagnostic.install(this)

        try {
            stateStore = StudyFlowStateStore(applicationContext)
            syncManager = FirebaseSyncManager(applicationContext)
            // Never wipe local SharedPreferences during onCreate() before checking Firestore on Source.SERVER.
            val bootUid = syncManager.currentUid()
            val lastUid = syncManager.getLastSignedInUid()
            if (bootUid != null && lastUid == null) {
                syncManager.setActiveAccountUid(bootUid)
            }

            try {
                stateStore.updateCloudAccountState(syncManager.accountState.value)
            } catch (_: Throwable) {
            }
            try {
                stateStore.syncNotificationPermission(NotificationHelper.hasNotificationPermission(this))
            } catch (_: Throwable) {
            }
            adManager = AdManager(this)
            audioEngine = StudyFlowAudioEngine()
            updateChecker = AppUpdateChecker(this)
            reviewManager = InAppReviewManager(this)
            try {
                ContextCompat.registerReceiver(
                    this,
                    floatingBuddyPauseReceiver,
                    IntentFilter().apply {
                        addAction(FloatingBuddyService.ACTION_TOGGLE_PAUSE)
                        addAction(FloatingBuddyService.ACTION_TASKS_UPDATED)
                    },
                    ContextCompat.RECEIVER_NOT_EXPORTED
                )
                floatingBuddyReceiverRegistered = true
            } catch (_: Throwable) {
            }

        // Mirror cloud account updates cleanly into UI state
        lifecycleScope.launch {
            try {
                syncManager.accountState.collect { account ->
                    stateStore.updateCloudAccountState(account)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
            }
        }

        // Reconcile any active/paused timer against wall-clock epoch time on cold start
        val completedWhileClosed = stateStore.reconcileTimerFromClock()
        if (completedWhileClosed) {
            handleCompletedSessionSideEffects(fireNotification = true)
        } else {
            syncTimerForegroundService()
        }
        syncStreakShieldReminder()
        pendingShortcutAction = intent?.action?.takeIf {
            it == ACTION_SHORTCUT_START_25M || it == ACTION_SHORTCUT_QUICK_ADD_TASK
        }
        pendingActionRoute = intent?.getStringExtra(NotificationHelper.EXTRA_ACTION_ROUTE)
            ?.trim()
            ?.takeIf { it.isNotBlank() }

        // Auto-push local mutations to Firestore with a 3.5-second debounce strictly scoped to signed-in UID
        stateStore.onLocalDataMutated = {
            try {
                val activeUid = syncManager.currentUid()
                val epoch = authEpoch.get()
                if (activeUid != null && !authTransitionInProgress.get()) {
                    syncManager.markLocalMutationPending(activeUid)
                    if (!syncManager.isOnline()) {
                        syncManager.setSyncStatus(CloudSyncStatus.OFFLINE_QUEUED)
                    }
                    autoSyncJob?.cancel()
                    autoSyncJob = lifecycleScope.launch {
                        try {
                            delay(AUTO_SYNC_DEBOUNCE_MS)
                            if (authEpoch.get() != epoch || authTransitionInProgress.get()) return@launch
                            if (syncManager.currentUid() != activeUid) return@launch
                            authSyncMutex.withLock {
                                if (authEpoch.get() != epoch || authTransitionInProgress.get()) return@withLock
                                if (syncManager.currentUid() != activeUid) return@withLock
                                if (!syncManager.hasPendingChangesFor(activeUid)) return@withLock
                                val snapshotMutationMs = syncManager.getLastLocalMutationMs()
                                val snapshotJson = stateStore.exportRawStateJson()
                                val snapshotPro = stateStore.uiState.value.personalization.proUnlocked
                                syncManager.pushState(
                                    rawStateJson = snapshotJson,
                                    proUnlocked = snapshotPro,
                                    silent = true,
                                    expectedUid = activeUid,
                                    pushedMutationMs = snapshotMutationMs
                                )
                            }
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: Throwable) {
                        }
                    }
                }
            } catch (_: Throwable) {
            }
        }

        // Sync explicit daily study target changes cleanly (debounced & cancelled to prevent racing slider writes)
        stateStore.onDailyTargetChanged = { targetHours, updatedAtMs ->
            try {
                stateStore.flushSave()
                StudyFlowWidgetUpdater.updateAllWidgets(this@MainActivity)
                val activeUid = syncManager.currentUid()
                val epoch = authEpoch.get()
                if (activeUid != null && !authTransitionInProgress.get()) {
                    syncManager.markLocalMutationPending(activeUid, updatedAtMs)
                    if (!syncManager.isOnline()) {
                        syncManager.setSyncStatus(CloudSyncStatus.OFFLINE_QUEUED)
                    } else {
                        dailyTargetSyncJob?.cancel()
                        dailyTargetSyncJob = lifecycleScope.launch {
                            try {
                                delay(300L)
                                if (authEpoch.get() != epoch || authTransitionInProgress.get()) return@launch
                                if (syncManager.currentUid() != activeUid) return@launch
                                val mins = Math.round(targetHours * 60f).coerceIn(60, 1200)
                                syncManager.pushDailyTarget(
                                    dailyTargetHours = targetHours,
                                    dailyGoalMinutes = mins,
                                    updatedAtMs = updatedAtMs,
                                    expectedUid = activeUid
                                )
                                flushCloudSyncNow()
                            } catch (e: CancellationException) {
                                throw e
                            } catch (_: Throwable) {
                            }
                        }
                    }
                }
            } catch (_: Throwable) {
            }
        }

        // Sync Streak Shield count (0..2) immediately to Firestore `users/{uid}` and profile doc
        stateStore.onStreakShieldsChanged = { shieldCount, updatedAtMs ->
            try {
                stateStore.flushSave()
                val activeUid = syncManager.currentUid()
                val epoch = authEpoch.get()
                if (activeUid != null && !authTransitionInProgress.get() && syncManager.isOnline()) {
                    lifecycleScope.launch {
                        try {
                            if (authEpoch.get() != epoch || syncManager.currentUid() != activeUid) return@launch
                            syncManager.pushStreakShields(
                                streakFreezes = shieldCount,
                                updatedAtMs = updatedAtMs,
                                expectedUid = activeUid
                            )
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: Throwable) {
                        }
                    }
                }
            } catch (_: Throwable) {
            }
        }

        // Sync Focus Debt / Weekend Recovery balance to Firestore `users/{uid}`
        stateStore.onRecoveryBalanceChanged = { recoveryMins, comebackCount, updatedAtMs ->
            try {
                stateStore.flushSave()
                val activeUid = syncManager.currentUid()
                val epoch = authEpoch.get()
                if (activeUid != null && !authTransitionInProgress.get() && syncManager.isOnline()) {
                    lifecycleScope.launch {
                        try {
                            if (authEpoch.get() != epoch || syncManager.currentUid() != activeUid) return@launch
                            syncManager.pushRecoveryBalance(
                                recoveryBalanceMinutes = recoveryMins,
                                comebackBadgeEarnedCount = comebackCount,
                                updatedAtMs = updatedAtMs,
                                expectedUid = activeUid
                            )
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: Throwable) {
                        }
                    }
                }
            } catch (_: Throwable) {
            }
        }
        stateStore.onEntitlementsChanged = {
            try {
                stateStore.flushSave()
                val activeUid = syncManager.currentUid()
                val epoch = authEpoch.get()
                if (activeUid != null && !authTransitionInProgress.get() && syncManager.isOnline()) {
                    lifecycleScope.launch {
                        try {
                            if (authEpoch.get() != epoch || syncManager.currentUid() != activeUid) return@launch
                            syncManager.pushEntitlementsSnapshot(
                                state = stateStore.uiState.value,
                                updatedAtMs = System.currentTimeMillis(),
                                expectedUid = activeUid
                            )
                            flushCloudSyncNow()
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: Throwable) {
                        }
                    }
                }
            } catch (_: Throwable) {
            }
        }

        try {
            enableEdgeToEdge(
                statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
                navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
            )
        } catch (_: Throwable) {
        }

        setContent {
            val uiState by stateStore.uiState.collectAsStateWithLifecycle()
            val dailyGoalMinutes by stateStore.dailyGoalMinutes.collectAsStateWithLifecycle()
            val isAuthReady by syncManager.isAuthReady.collectAsStateWithLifecycle()
            val isPersistedSignedIn = remember(uiState.cloudAccount.isSignedIn, uiState.cloudAccount.uid, isAuthReady) {
                syncManager.isPersistedSignedIn()
            }
            val syncedUiState = remember(uiState, dailyGoalMinutes) {
                val safeGoalMins = dailyGoalMinutes.coerceIn(60, XpCalculator.MAX_DAILY_GOAL_MINUTES)
                val safeHours = safeGoalMins / 60f
                val safeCap = XpCalculator.dailyXpCapForGoal(safeGoalMins)
                if (uiState.dailyGoalMinutes == safeGoalMins &&
                    kotlin.math.abs(uiState.planner.dailyHoursLimit - safeHours) < 0.001f &&
                    uiState.dailyXpCap == safeCap
                ) {
                    uiState
                } else {
                    uiState.copy(
                        dailyGoalMinutes = safeGoalMins,
                        dailyXpCap = safeCap,
                        planner = uiState.planner.copy(dailyHoursLimit = safeHours)
                    )
                }
            }
            var showSplash by rememberSaveable { mutableStateOf(!stateStore.uiState.value.timer.isRunning) }
            val canDismissSplash = isAuthReady && !isInitialAuthRestoreRunning

            // If Firebase Auth restores an existing session on a fresh/empty local cache (e.g., reinstall),
            // hold the splash briefly while hydrating the user's real Firestore data first.
            LaunchedEffect(isAuthReady) {
                if (!isAuthReady) return@LaunchedEffect
                val uid = syncManager.currentUid() ?: return@LaunchedEffect
                val snap = stateStore.uiState.value
                val looksEmptyLocal = snap.lifetimeXp == 0 &&
                    snap.todayMinutes == 0 &&
                    snap.subjects.isEmpty() &&
                    snap.tasks.isEmpty() &&
                    snap.planner.targets.isEmpty() &&
                    !stateStore.hasSavedDailyTarget() &&
                    snap.personalization.username.isBlank() &&
                    !syncManager.hasPendingChangesFor(uid)
                if (looksEmptyLocal && syncManager.isOnline() && !authTransitionInProgress.get()) {
                    isInitialAuthRestoreRunning = true
                    val epoch = authEpoch.incrementAndGet()
                    try {
                        recoverCloudAccountAfterSignIn(expectedUid = uid, epoch = epoch)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Throwable) {
                    } finally {
                        isInitialAuthRestoreRunning = false
                    }
                }
            }

            // Keep screen awake ONLY while the timer is actively running in Fullscreen Focus
            DisposableEffect(uiState.timer.isFullscreen, uiState.timer.isRunning) {
                try {
                    if (uiState.timer.isFullscreen && uiState.timer.isRunning) {
                        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    } else {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    }
                } catch (_: Throwable) {
                }
                onDispose {
                    try {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    } catch (_: Throwable) {
                    }
                }
            }

            // Notifications are now introduced cleanly in PermissionsSetupScreen (never forced on cold launch)

            // Keep Focus Blocker's strict-lock state synced with live timer state
            LaunchedEffect(uiState.timer.isRunning, uiState.timer.mode, uiState.timer.strictModeEnabled) {
                val strictActive = uiState.timer.isRunning &&
                    uiState.timer.mode != TimerMode.BREAK &&
                    uiState.timer.strictModeEnabled
                BlockerStore.setStrictFocusActive(this@MainActivity, strictActive)
            }

            // Keep system status/navigation bar icons legible across Dark & Light mode wallpapers
            DisposableEffect(uiState.isDarkTheme) {
                try {
                    val forceLightIcons = uiState.isDarkTheme
                    WindowInsetsControllerCompat(window, window.decorView).apply {
                        isAppearanceLightStatusBars = !forceLightIcons
                        isAppearanceLightNavigationBars = !forceLightIcons
                    }
                } catch (_: Throwable) {
                }
                onDispose {}
            }

            // Drift-free monotonic timer ticker (only emits when second value changes)
            LaunchedEffect(uiState.timer.isRunning) {
                while (uiState.timer.isRunning) {
                    val completed = stateStore.tickTimer()
                    if (completed) {
                        handleCompletedSessionSideEffects(fireNotification = false)
                        break
                    }
                    val waitMs = (1_000L - (SystemClock.elapsedRealtime() % 1_000L)).coerceIn(250L, 1_000L)
                    delay(waitMs)
                }
            }

            // Battery-friendly exact local-midnight rollover so daily stats & charts reset automatically at 12:00 AM
            LaunchedEffect(Unit) {
                while (true) {
                    val nowCal = Calendar.getInstance()
                    val nextMidnight = (nowCal.clone() as Calendar).apply {
                        add(Calendar.DAY_OF_YEAR, 1)
                        set(Calendar.HOUR_OF_DAY, 0)
                        set(Calendar.MINUTE, 0)
                        set(Calendar.SECOND, 2)
                        set(Calendar.MILLISECOND, 0)
                    }
                    val sleepMs = (nextMidnight.timeInMillis - nowCal.timeInMillis).coerceAtLeast(15_000L)
                    delay(sleepMs)
                    stateStore.ensureTodayBucket()
                    stateStore.flushSave()
                    StudyFlowWidgetUpdater.updateAllWidgets(this@MainActivity)
                }
            }

            // Execute home-screen app shortcut cleanly as soon as splash finishes (or immediately if already dismissed)
            LaunchedEffect(showSplash, pendingShortcutAction) {
                val action = pendingShortcutAction
                if (!showSplash && action != null) {
                    pendingShortcutAction = null
                    executeShortcutAction(action)
                }
            }

            // Keep offline synthesized ambient audio synced cleanly with timer running & mute state
            LaunchedEffect(
                uiState.timer.isRunning,
                uiState.timer.soundMuted,
                uiState.timer.ambientSound,
                uiState.timer.ambientVolume
            ) {
                val sound = uiState.timer.ambientSound
                val volume = uiState.timer.ambientVolume
                if (uiState.timer.isRunning && !uiState.timer.soundMuted && sound != AmbientSound.OFF) {
                    audioEngine.startAmbient(sound, volume)
                } else {
                    audioEngine.setVolume(volume)
                    if (!uiState.timer.isRunning || uiState.timer.soundMuted || sound == AmbientSound.OFF) {
                        audioEngine.stopAmbient()
                    }
                }
            }

            StudyFlowAppRoot(
                state = syncedUiState,
                showSplash = showSplash,
                isAuthReady = isAuthReady,
                isPersistedSignedIn = isPersistedSignedIn,
                canDismissSplash = canDismissSplash,
                onSplashFinished = { showSplash = false },
                onSelectTab = { tab ->
                    val changed = tab != stateStore.uiState.value.activeTab
                    stateStore.selectTab(tab)
                    if (changed) {
                        val snap = stateStore.uiState.value
                        val t = snap.timer
                        if (!t.soundMuted && ::audioEngine.isInitialized) {
                            audioEngine.playUiClick()
                        }
                        adManager.onTabSwitched(
                            isTimerRunning = t.isRunning,
                            isFullscreen = t.isFullscreen,
                            completedSessionsCount = snap.sessionHistory.size
                        )
                    }
                },
                onToggleAlerts = { handleToggleAlerts() },
                onToggleTheme = { stateStore.toggleTheme() },
                onToggleBuddyCollapsed = { stateStore.toggleBuddyCollapsed() },
                onSetBuddyBubbleOpen = { open -> stateStore.setBuddyBubbleOpen(open) },
                onBuddyOffsetChange = { offsetDp, persistNow ->
                    stateStore.setBuddyVerticalOffset(offsetDp, persistNow)
                },
                onSelectTimerMode = { mode -> stateStore.selectTimerMode(mode) },
                onDialDurationChange = { minutes, persistNow ->
                    stateStore.setActiveDialDurationMinutes(minutes, persistNow)
                },
                onSetFocusPreset = { minutes -> stateStore.setFocusDurationMinutes(minutes, persistNow = true) },
                onSetBreakDuration = { minutes -> stateStore.setBreakDurationMinutes(minutes) },
                onStartOrResumeTimer = {
                    stateStore.startOrResumeTimer()
                    syncTimerForegroundService()
                    publishLiveSocialStatus()
                },
                onPauseTimer = {
                    stateStore.pauseTimer()
                    FocusTimerService.stop(this@MainActivity)
                    publishLiveSocialStatus()
                },
                onResetTimer = {
                    stateStore.resetTimer()
                    FocusTimerService.stop(this@MainActivity)
                    publishLiveSocialStatus()
                },
                onFinishCountUp = {
                    stateStore.finishCountUpSessionEarly()
                    handleCompletedSessionSideEffects(fireNotification = false)
                    publishLiveSocialStatus()
                },
                onEndAndSaveSession = {
                    stateStore.endAndSaveActiveSession()
                    handleCompletedSessionSideEffects(fireNotification = false)
                    publishLiveSocialStatus()
                },
                onSetFullscreen = { fullscreen -> stateStore.setFullscreen(fullscreen) },
                onSelectSubject = { subjectId -> stateStore.selectSubject(subjectId) },
                onAddSubject = { name, colorHex -> stateStore.addSubject(name, colorHex) },
                onDeleteSubject = { subjectId -> stateStore.deleteSubject(subjectId) },
                onSelectTask = { task -> stateStore.selectFocusTask(task) },
                onAddQuickTask = { title, duration, subjectId ->
                    stateStore.addQuickTask(title, duration, subjectId)
                },
                onSelectClockStyle = { style -> stateStore.setClockStyle(style) },
                onSelectClockFont = { font -> stateStore.setClockFont(font) },
                onSelectAmbientSound = { sound -> stateStore.setAmbientSound(sound) },
                onAmbientVolumeChange = { volume, persistNow ->
                    stateStore.setAmbientVolume(volume, persistNow)
                    audioEngine.setVolume(volume)
                },
                onSelectChimeTone = { tone -> stateStore.setChimeTone(tone) },
                onPreviewChime = { tone -> audioEngine.playChime(tone) },
                onToggleAutoPomodoro = { enabled -> stateStore.setAutoPomodoroEnabled(enabled) },
                onToggleContinuousMode = { enabled -> stateStore.setContinuousModeEnabled(enabled) },
                onToggleAutoFullscreen = { enabled -> stateStore.setAutoFullscreenOnStart(enabled) },
                onExtendSession = { extraMinutes ->
                    val added = stateStore.extendActiveSession(extraMinutes)
                    if (added > 0) {
                        syncTimerForegroundService()
                    }
                    added
                },
                onSkipBreak = {
                    stateStore.skipBreak()
                    syncTimerForegroundService()
                },
                onToggleSoundMuted = { stateStore.toggleSoundMuted() },
                onStartBreakAfterComplete = {
                    stateStore.startBreakAfterComplete()
                    syncTimerForegroundService()
                },
                onDismissSessionComplete = {
                    stateStore.dismissSessionComplete()
                    val snap = stateStore.uiState.value
                    val t = snap.timer
                    val completedCount = snap.sessionHistory.size
                    val requestedReview = if (::reviewManager.isInitialized) {
                        reviewManager.maybeRequestReview(
                            activity = this@MainActivity,
                            completedSessionsCount = completedCount,
                            currentStreakDays = snap.streakDays,
                            isTimerRunning = t.isRunning
                        )
                    } else {
                        false
                    }
                    if (!requestedReview) {
                        adManager.maybeShowBreakInterstitial(
                            isTimerRunning = t.isRunning,
                            isFullscreen = t.isFullscreen,
                            completedSessionsCount = completedCount
                        )
                    }
                },
                onApplyStreakFreeze = { stateStore.applyStreakFreeze() },
                onUpdateGoalTitle = { title -> stateStore.updateDailyGoalTitle(title) },
                onLogQuickMinutes = { mins -> stateStore.logQuickFocusMinutes(mins) },
                onSaveTask = { existingId, title, subjectId, priority, duration, due ->
                    stateStore.saveTask(existingId, title, subjectId, priority, duration, due)
                },
                onSaveTaskFull = { existingId, title, subjectId, priority, duration, due, estPomos, isHalfTime, subTasks, notes ->
                    stateStore.saveTaskFull(
                        existingId = existingId,
                        title = title,
                        subjectId = subjectId,
                        priority = priority,
                        durationMinutes = duration,
                        dueDateKey = due,
                        estimatedPomodoros = estPomos,
                        isHalfTime = isHalfTime,
                        subTasks = subTasks,
                        notes = notes
                    )
                },
                onToggleTaskCompleted = { taskId -> stateStore.toggleTaskCompleted(taskId) },
                onDeleteTask = { taskId -> stateStore.deleteTask(taskId) },
                onRestoreTask = { task -> stateStore.restoreTask(task) },
                onFocusTask = { task -> stateStore.startFocusForTask(task) },
                onSetPlannerDailyHours = { hours, persistNow ->
                    stateStore.setPlannerDailyHours(hours, persistNow)
                },
                onTogglePlannerRestDay = { dayIdx -> stateStore.togglePlannerRestDay(dayIdx) },
                onSavePlannerTarget = { existingId, name, colorHex, examDateKey, difficulty, totalHours, doneHours ->
                    stateStore.savePlannerTarget(
                        existingId = existingId,
                        name = name,
                        colorHex = colorHex,
                        examDateKey = examDateKey,
                        difficulty = difficulty,
                        totalHoursNeeded = totalHours,
                        hoursCompleted = doneHours
                    )
                },
                onDeletePlannerTarget = { targetId -> stateStore.deletePlannerTarget(targetId) },
                onStartStudyBlock = { block -> stateStore.startFocusForStudyBlock(block) },
                onConvertBlockToTask = { block -> stateStore.convertBlockToTask(block) },
                onApplySmartSchedule = { hrs: Float, blocks -> stateStore.applySmartSchedule(hrs, blocks) },
                onSaveExam = { existingId, name, colorHex, examDateKey, targetNotes, dailyReminderEnabled, totalHoursNeeded ->
                    stateStore.saveExam(
                        existingId = existingId,
                        name = name,
                        colorHex = colorHex,
                        examDateKey = examDateKey,
                        targetNotes = targetNotes,
                        dailyReminderEnabled = dailyReminderEnabled,
                        totalHoursNeeded = totalHoursNeeded
                    )
                    if (dailyReminderEnabled &&
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        !NotificationHelper.hasNotificationPermission(this)
                    ) {
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                },
                onUpdateDailyReminder = { enabled, hour, minute ->
                    stateStore.setDailyReminder(enabled, hour, minute)
                    if (enabled &&
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        !NotificationHelper.hasNotificationPermission(this)
                    ) {
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else if (enabled) {
                        stateStore.setAlertsEnabled(NotificationHelper.hasNotificationPermission(this))
                    }
                },
                onApplyLook = { look -> stateStore.applyCompleteLook(look) },
                onSelectPalette = { id -> stateStore.setPalette(id) },
                onSelectAccent = { id -> stateStore.setAccent(id) },
                onSelectWallpaper = { id -> stateStore.setWallpaper(id) },
                onClaimQuestXp = { questId, reward -> stateStore.claimQuestXp(questId, reward) },
                onClaimBadgeXp = { badgeId, reward -> stateStore.claimBadgeXp(badgeId, reward) },
                onBuyOrEquipSkin = { skinId, cost -> stateStore.buyOrEquipBuddySkin(skinId, cost) },
                onSelectBuddyDesign = { designId -> stateStore.setBuddyDesign(designId) },
                onPurchaseStreakFreeze = { stateStore.purchaseStreakFreeze() },
                onSelectLanguage = { code -> stateStore.setLanguage(code) },
                onConfirmLanguageSelection = { code -> stateStore.markLanguageSelected(code) },
                onTogglePinTop3Task = { taskId -> stateStore.togglePinTop3Task(taskId) },
                onSetAnchorTask = { taskId, title, completed ->
                    stateStore.setAnchorTask(taskId, title, completed)
                },
                onToggleAnchorTaskCompleted = { stateStore.toggleAnchorTaskCompleted() },
                onToggleDynamicSkyTint = { enabled -> stateStore.setDynamicSkyTintEnabled(enabled) },
                onToggleAmbientParticles = { enabled -> stateStore.setAmbientParticlesEnabled(enabled) },
                onDismissStreakShieldNotice = { stateStore.dismissStreakShieldNotice() },
                onDismissRecoveryNotice = { stateStore.dismissRecoveryNotice() },
                onToggleHaptics = { enabled -> stateStore.setHapticsEnabled(enabled) },
                onUnlockCustomization = { category, itemId, costXp ->
                    stateStore.unlockCustomization(category, itemId, costXp)
                },
                onUnlockAllLooks = {
                    stateStore.unlockAllLooks()
                    flushCloudSyncNow()
                },
                onGoogleSignIn = { handleGoogleSignIn() },
                onEmailSignIn = { email, password -> handleEmailSignIn(email, password) },
                onEmailSignUp = { name, email, password -> handleEmailSignUp(name, email, password) },
                onEmailForgotPassword = { email -> handleEmailForgotPassword(email) },
                onSignOut = { handleSignOut() },
                onDeleteAccount = { reauthPassword -> handleDeleteAccount(reauthPassword) },
                hasUnsyncedChanges = syncManager.hasPendingChangesFor(syncManager.currentUid()),
                requiresPasswordReauth = syncManager.requiresPasswordReauthForDelete(),
                onCompleteOnboardingSetup = { hours, tags ->
                    if (syncManager.currentUid() != null) {
                        stateStore.completeOnboardingSetup(hours, tags)
                    } else {
                        stateStore.startExplicitGuestSession(hours, tags)
                    }
                },
                onMarkOnboardingSeen = { stateStore.markOnboardingSeen() },
                onMarkTourCompleted = { stateStore.markTourCompleted() },
                onStart25mSprint = {
                    stateStore.selectTimerMode(TimerMode.FOCUS)
                    stateStore.setFocusDurationMinutes(25, persistNow = true)
                    stateStore.startOrResumeTimer()
                    stateStore.setFullscreen(true)
                    syncTimerForegroundService()
                    publishLiveSocialStatus()
                },
                onUiClick = {
                    if (::audioEngine.isInitialized) {
                        audioEngine.playUiClick()
                    }
                },
                onResetAllData = { stateStore.resetAllAppData() },
                availableUpdate = availableUpdate,
                onDismissUpdate = { availableUpdate = null },
                onCheckForUpdates = { handleCheckForUpdates() },
                updateNotice = updateNotice,
                onClearUpdateNotice = { updateNotice = null },
                adNotice = adNotice,
                onClearAdNotice = { adNotice = null },
                onWatchXpAd = { handleWatchXpAd() },
                onWatchFreezeAd = { handleWatchFreezeAd() },
                onWatchDoubleXpAd = { handleWatchDoubleXpAd() },
                onReportSaved = {
                    val snap = stateStore.uiState.value
                    val t = snap.timer
                    adManager.maybeShowBreakInterstitial(
                        isTimerRunning = t.isRunning,
                        isFullscreen = t.isFullscreen,
                        completedSessionsCount = snap.sessionHistory.size
                    )
                },
                onSelectEnergyLevel = { lvl -> stateStore.setEnergyLevel(lvl) },
                onSelectReflection = { logId, lvl -> stateStore.updateSessionReflection(logId, lvl) },
                onToggleStrictMode = { enabled -> stateStore.setStrictModeEnabled(enabled) },
                onExitStrictEarly = {
                    stateStore.exitStrictModeEarly()
                    FocusTimerService.stop(this@MainActivity)
                    publishLiveSocialStatus()
                },
                onToggleExamWeekMode = { enabled ->
                    stateStore.setExamWeekMinimalMode(enabled)
                    BlockerStore.setExamModeActive(this@MainActivity, enabled)
                },
                onPinExam = { examId -> stateStore.setPinnedExamId(examId) },
                onRateFocusQuality = { logId, rating -> stateStore.updateSessionFocusRating(logId, rating) },
                onTakeSmartBreak5m = {
                    stateStore.startSmartBreak5m()
                    syncTimerForegroundService()
                    publishLiveSocialStatus()
                    stateStore.flushSave()
                    StudyFlowWidgetUpdater.updateAllWidgets(this@MainActivity)
                },
                onPreviewAmbient3s = { sound, onDone ->
                    if (::audioEngine.isInitialized) {
                        audioEngine.previewAmbient3s(
                            sound = sound,
                            volume = stateStore.uiState.value.timer.ambientVolume.coerceIn(0.25f, 1f),
                            onFinished = { runOnUiThread { onDone() } }
                        )
                    } else {
                        onDone()
                    }
                },
                onPreviewChime3s = { tone, onDone ->
                    if (::audioEngine.isInitialized) {
                        audioEngine.previewChime3s(
                            tone = tone,
                            volume = 0.72f,
                            onFinished = { runOnUiThread { onDone() } }
                        )
                    } else {
                        onDone()
                    }
                },
                onStopAudioPreview = {
                    if (::audioEngine.isInitialized) {
                        audioEngine.stopPreview()
                    }
                },
                onScheduleRevision = { topic -> stateStore.scheduleSpacedRevision(topic) },
                onWelcomeBackResume = { stateStore.setWelcomeBackPrompt(false) },
                onWelcomeBackRestart = {
                    stateStore.setWelcomeBackPrompt(false)
                    stateStore.resetTimer()
                    stateStore.startOrResumeTimer()
                    syncTimerForegroundService()
                },
                onDismissIncomingNudge = {
                    stateStore.setIncomingNudge(null)
                    lifecycleScope.launch { syncManager.clearIncomingNudge() }
                },
                onDismissNewYearBanner = { stateStore.dismissNewYearBanner() },
                onEquipNewYearBundle = { stateStore.equipNewYearBundle() },
                onRefreshLeaderboard = { handleRefreshLeaderboard() },
                onClaimUsername = { rawUser, rawTag, cb -> handleClaimUsername(rawUser, rawTag, cb) },
                onCreateRoom = { roomName, cb -> handleCreateRoom(roomName, cb) },
                onCreateRoomConfig = { config, cb -> handleCreateRoomConfig(config, cb) },
                onJoinRoom = { code, cb -> handleJoinRoom(code, cb) },
                onRefreshRoom = { handleRefreshRoom() },
                onLeaveRoom = {
                    val roomIdToLeave = stateStore.uiState.value.studyRoom?.let {
                        it.roomId.ifBlank { it.code }
                    }.orEmpty().ifBlank { stateStore.getSavedStudyRoomCode() }
                    stateStore.updateStudyRoom(null)
                    synchronized(listenerLock) {
                        roomListener?.remove()
                        roomListener = null
                        observedRoomCode = null
                    }
                    if (roomIdToLeave.isNotBlank()) {
                        lifecycleScope.launch {
                            syncManager.leaveStudyRoom(roomIdToLeave)
                        }
                    }
                },
                onNudgeMember = { targetUid, cb -> handleNudgeMember(targetUid, cb) },
                publicRoomCounts = publicRoomCounts,
                publicRoomDirectory = publicRoomDirectory,
                onRefreshPublicRooms = { handleRefreshPublicRooms() },
                onJoinPublicRoom = { spec, cb -> handleJoinPublicRoom(spec, cb) },
                onUpdateRoomAdmin = { roomId, update, cb -> handleUpdateRoomAdmin(roomId, update, cb) },
                onRemoveRoomMember = { roomId, targetUid, cb -> handleRemoveRoomMember(roomId, targetUid, cb) },
                onSendRoomReaction = { roomId, reaction, cb -> handleSendRoomReaction(roomId, reaction, cb) },
                onUnlockPromoBadge = { badgeId -> stateStore.unlockPromoBadge(badgeId) },
                onCheckUsernameAvailability = { raw -> syncManager.checkUsernameAvailability(raw) },
                onCompleteUserProfile = { displayName, username, gender, studyTrack, dailyGoalHours, onDone ->
                    handleCompleteUserProfile(displayName, username, gender, studyTrack, dailyGoalHours, onDone)
                },
                onUpdateProfileDetails = { displayName, gender, studyTrack ->
                    handleUpdateProfileDetails(displayName, gender, studyTrack)
                },
                onClearCloudStatusMessage = { syncManager.clearStatusMessage() },
                onMarkPermissionsSetupSeen = { stateStore.markPermissionsSetupSeen() },
                onToggleFloatingBuddy = { enabled -> stateStore.setFloatingBuddyEnabled(enabled) },
                onToggleFocusBlocker = { enabled -> stateStore.setFocusBlockerEnabled(enabled) },
                quickAddFocusTrigger = quickAddFocusTrigger,
                remoteAnnouncement = remoteAnnouncement,
                onDismissRemoteAnnouncement = { dismissedId ->
                    syncManager.dismissAnnouncement(dismissedId)
                    if (remoteAnnouncement?.id == dismissedId) {
                        remoteAnnouncement = null
                    }
                },
                pendingActionRoute = pendingActionRoute,
                onConsumePendingActionRoute = { pendingActionRoute = null },
                bannerContent = {
                    AdMobAdaptiveBanner(adsInitialized = adsReady)
                }
            )
        }

        // Defer AdMob init slightly so first Compose frame renders immediately
        try {
            window.decorView.post {
                try {
                    adManager.initialize {
                        adsReady = true
                    }
                } catch (_: Throwable) {
                }
            }
        } catch (_: Throwable) {
        }

        // Prompt once for Android 13+ notification permission after first frame settles (~800ms)
        lifecycleScope.launch {
            try {
                delay(800L)
                maybeRequestNotificationPermissionOnStartup()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
            }
        }

        // Silent background cold-launch update check (Play Store FLEXIBLE + itch.io version.json)
        lifecycleScope.launch {
            try {
                updateChecker.checkPlayInAppUpdate(
                    activity = this@MainActivity,
                    launcher = updateFlowLauncher,
                    onDownloaded = { updateChecker.completeDownloadedPlayUpdate() }
                )
                delay(1_200L)
                val result = updateChecker.checkRemoteManifest(BuildConfig.VERSION_NAME)
                if (result is UpdateCheckResult.UpdateFound) {
                    availableUpdate = result.update
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
            }
        }
        } catch (t: Throwable) {
            CrashDiagnostic.recordNonFatal(this, "MainActivity.onCreate", t)
        }
    }

    private fun maybeRequestNotificationPermissionOnStartup() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        if (isFinishing || isDestroyed || !lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) return
        val prefs = getSharedPreferences("studyflow_prefs", Context.MODE_PRIVATE)
        if (prefs.getBoolean("sf_notif_prompted", false)) return
        try {
            if (!NotificationHelper.hasNotificationPermission(this)) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } catch (_: Throwable) {
        } finally {
            prefs.edit().putBoolean("sf_notif_prompted", true).apply()
        }
    }

    private fun handleToggleAlerts() {
        val currentEnabled = stateStore.uiState.value.alertsEnabled
        if (currentEnabled) {
            stateStore.setAlertsEnabled(false)
            return
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (NotificationHelper.hasNotificationPermission(this)) {
                stateStore.setAlertsEnabled(true)
            } else {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            val allowed = NotificationHelper.hasNotificationPermission(this)
            stateStore.setAlertsEnabled(allowed)
        }
    }

    private fun handleAfterSignIn(newUid: String, previousUidOverride: String? = null) {
        val epoch = authEpoch.incrementAndGet()
        autoSyncJob?.cancel()
        cloudSyncJob?.cancel()
        socialSyncJob?.cancel()
        cloudSyncJob = lifecycleScope.launch {
            authTransitionInProgress.set(true)
            try {
                recoverCloudAccountAfterSignIn(
                    expectedUid = newUid,
                    epoch = epoch,
                    previousUidOverride = previousUidOverride
                )
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
            } finally {
                authTransitionInProgress.set(false)
            }
        }
    }

    private suspend fun recoverCloudAccountAfterSignIn(
        expectedUid: String,
        epoch: Long,
        previousUidOverride: String? = null
    ) {
        authSyncMutex.withLock {
            if (authEpoch.get() != epoch || syncManager.currentUid() != expectedUid) return@withLock

            val previousUid = previousUidOverride ?: syncManager.getLastSignedInUid()
            val hasGuestSession = stateStore.uiState.value.personalization.guestId.isNotBlank()
            val switchingFromDifferentAccount = previousUid != null && previousUid != expectedUid
            val switchingFromGuest = previousUid == null && hasGuestSession

            // 1. ALWAYS read Firestore FIRST before wiping or mutating any local data.
            val (stateResult, profileResult) = coroutineScope {
                val stateDeferred = async {
                    withTimeoutOrNull(CLOUD_RESTORE_TIMEOUT_MS) {
                        syncManager.pullState(expectedUid = expectedUid, silent = false)
                    } ?: Result.failure(IllegalStateException("Cloud state sync timed out; keeping local cache."))
                }
                val profileDeferred = async {
                    withTimeoutOrNull(CLOUD_RESTORE_TIMEOUT_MS) {
                        syncManager.pullProfile(expectedUid = expectedUid)
                    } ?: Result.failure(IllegalStateException("Cloud profile sync timed out; keeping local cache."))
                }
                stateDeferred.await() to profileDeferred.await()
            }
            if (authEpoch.get() != epoch || syncManager.currentUid() != expectedUid) return@withLock

            val pulledState = stateResult.getOrNull()
            val pulledProfile = profileResult.getOrNull()
            val hasRemoteState = pulledState != null && !pulledState.stateJson.isNullOrBlank()

            // Stop active guest/previous-account background services only after checking cloud state.
            if (switchingFromDifferentAccount || switchingFromGuest) {
                FocusTimerService.stop(this@MainActivity)
                FloatingBuddyService.stop(this@MainActivity)
                NotificationHelper.cancelAwayNudge(this@MainActivity)
                BlockerStore.setStrictFocusActive(this@MainActivity, false)
                if (::audioEngine.isInitialized) {
                    audioEngine.stopAmbient()
                }
                publicRoomCounts = emptyMap()
                publicRoomDirectory = emptyList()
            }

            syncManager.setActiveAccountUid(expectedUid)

            val hasPendingSameAccount = !switchingFromDifferentAccount &&
                !switchingFromGuest &&
                syncManager.hasPendingChangesFor(expectedUid)
            val localRawBeforeMerge = stateStore.exportRawStateJson()
            val localHasMeaningfulData = hasMeaningfulStudyData(localRawBeforeMerge)
            var shouldPushMergedBack = false

            if (switchingFromDifferentAccount) {
                if (hasRemoteState) {
                    // Different signed-in account: replace strictly so account A never leaks into account B.
                    stateStore.applyRemoteCloudState(
                        remoteJson = pulledState!!.stateJson,
                        remoteProUnlocked = pulledState.proUnlocked,
                        strictReplace = true
                    )
                } else if (stateResult.isSuccess && profileResult.isSuccess && pulledState == null && pulledProfile == null) {
                    stateStore.resetLocalStateForAccountSwitch()
                }
            } else if (hasRemoteState) {
                // Same account OR guest signing in: ALWAYS merge local + remote by ID / maxOf / newest timestamp
                // so yesterday's study hours, saved tasks, and settings are never lost!
                stateStore.applyRemoteCloudState(
                    remoteJson = pulledState!!.stateJson,
                    remoteProUnlocked = pulledState.proUnlocked,
                    strictReplace = false
                )
                shouldPushMergedBack = hasPendingSameAccount || localHasMeaningfulData
            } else if (localHasMeaningfulData && syncManager.isOnline()) {
                // Remote state doc does not exist yet (or is empty), keep local data and back it up to cloud!
                shouldPushMergedBack = true
            }

            if (pulledProfile != null) {
                stateStore.applyRemoteProfileIfPresent(pulledProfile)
            }

            stateStore.markOnboardingSeen()
            stateStore.flushSave()

            if (shouldPushMergedBack && syncManager.isOnline() &&
                authEpoch.get() == epoch && syncManager.currentUid() == expectedUid
            ) {
                val mergedJson = stateStore.exportRawStateJson()
                val mergedPro = stateStore.uiState.value.personalization.proUnlocked
                syncManager.pushState(
                    rawStateJson = mergedJson,
                    proUnlocked = mergedPro,
                    silent = true,
                    expectedUid = expectedUid
                )
            }

            if (hasRemoteState || pulledProfile != null || shouldPushMergedBack) {
                syncStreakShieldReminder()
                publishLiveSocialStatus()
                handleRefreshRoom()
            }
        }
    }

    private fun hasMeaningfulStudyData(rawJson: String?): Boolean {
        if (rawJson.isNullOrBlank()) return false
        return try {
            val obj = org.json.JSONObject(rawJson)
            (obj.optJSONArray("tasks")?.length() ?: 0) > 0 ||
                (obj.optJSONArray("sessionHistory")?.length() ?: 0) > 0 ||
                (obj.optJSONArray("plannerTargets")?.length() ?: 0) > 0 ||
                (obj.optJSONObject("dailyMinutes")?.length() ?: 0) > 0 ||
                obj.optInt("xp", 0) > 0
        } catch (_: Throwable) {
            false
        }
    }

    private fun triggerAutoCloudSync(reason: String) {
        if (!::syncManager.isInitialized || !::stateStore.isInitialized) return
        if (!syncManager.isAuthReady.value) return
        val activeUid = syncManager.currentUid() ?: return
        if (authTransitionInProgress.get()) return
        if (reason == "onStart") {
            val nowElapsed = SystemClock.elapsedRealtime()
            if (lastOnStartSyncElapsedMs != 0L && nowElapsed - lastOnStartSyncElapsedMs < 30_000L) {
                return
            }
            lastOnStartSyncElapsedMs = nowElapsed
        }
        val epoch = authEpoch.get()
        if (!syncManager.isOnline()) {
            if (syncManager.hasPendingChangesFor(activeUid)) {
                syncManager.setSyncStatus(CloudSyncStatus.OFFLINE_QUEUED)
            }
            return
        }
        cloudSyncJob?.cancel()
        cloudSyncJob = lifecycleScope.launch {
            try {
                authSyncMutex.withLock {
                    if (authEpoch.get() != epoch || authTransitionInProgress.get()) return@withLock
                    if (syncManager.currentUid() != activeUid) return@withLock
                    if (!syncManager.isOnline()) {
                        if (syncManager.hasPendingChangesFor(activeUid)) {
                            syncManager.setSyncStatus(CloudSyncStatus.OFFLINE_QUEUED)
                        }
                        return@withLock
                    }

                    // 1. Check remote cloud state first if this device has never synced yet,
                    //    so a quick local theme/setting edit after reinstall never overwrites cloud history!
                    val prevSyncedMs = syncManager.getLastSyncedAtMs(activeUid)
                    val hadPending = syncManager.hasPendingChangesFor(activeUid)
                    if (hadPending && prevSyncedMs <= 0L) {
                        val initialPullRes = withTimeoutOrNull(STARTUP_NETWORK_TIMEOUT_MS) {
                            syncManager.pullState(expectedUid = activeUid, silent = true)
                        }
                        if (authEpoch.get() != epoch || syncManager.currentUid() != activeUid) return@withLock
                        val initialPulled = initialPullRes?.getOrNull()
                        if (initialPulled != null && !initialPulled.stateJson.isNullOrBlank()) {
                            stateStore.applyRemoteCloudState(
                                remoteJson = initialPulled.stateJson,
                                remoteProUnlocked = initialPulled.proUnlocked,
                                strictReplace = false
                            )
                            withContext(Dispatchers.IO) {
                                stateStore.flushSave()
                            }
                            syncStreakShieldReminder()
                        }
                    }

                    // 2. Upload any pending local changes made offline or before the debounce fired
                    if (hadPending) {
                        val snapshotMutationMs = syncManager.getLastLocalMutationMs()
                        val pushRes = syncManager.pushState(
                            rawStateJson = stateStore.exportRawStateJson(),
                            proUnlocked = stateStore.uiState.value.personalization.proUnlocked,
                            silent = true,
                            expectedUid = activeUid,
                            pushedMutationMs = snapshotMutationMs
                        )
                        if (authEpoch.get() != epoch || syncManager.currentUid() != activeUid) return@withLock
                        // Never overwrite un-uploaded local changes (like a new theme) with a stale cloud snapshot.
                        if (pushRes.isFailure || syncManager.hasPendingChangesFor(activeUid)) return@withLock
                    }

                    // 3. Pull latest cloud state from server on ON_START or reconnect (silent so UI never flickers)
                    val pulledRes = withTimeoutOrNull(STARTUP_NETWORK_TIMEOUT_MS) {
                        syncManager.pullState(expectedUid = activeUid, silent = true)
                    } ?: Result.failure(IllegalStateException("Cloud pull timed out"))
                    if (authEpoch.get() != epoch || syncManager.currentUid() != activeUid) return@withLock
                    val pulled = pulledRes.getOrNull()
                    if (pulled != null && !pulled.isFromCache && !pulled.stateJson.isNullOrBlank()) {
                        val lastLocalMutationMs = syncManager.getLastLocalMutationMs()
                        val remoteIsNewer = (prevSyncedMs <= 0L || pulled.updatedAtMs > prevSyncedMs) &&
                            pulled.updatedAtMs > lastLocalMutationMs
                        if (remoteIsNewer && !syncManager.hasPendingChangesFor(activeUid)) {
                            stateStore.applyRemoteCloudState(
                                remoteJson = pulled.stateJson,
                                remoteProUnlocked = pulled.proUnlocked,
                                strictReplace = false
                            )
                            withContext(Dispatchers.IO) {
                                stateStore.flushSave()
                            }
                            syncStreakShieldReminder()
                        }
                    } else if (pulledRes.isSuccess && pulled == null && syncManager.isOnline() && !hadPending) {
                        // Do NOT push empty local defaults on startup! Only restore profile if present.
                        val existingProfileRes = withTimeoutOrNull(STARTUP_NETWORK_TIMEOUT_MS) {
                            syncManager.pullProfile(expectedUid = activeUid)
                        } ?: Result.failure(IllegalStateException("Cloud profile check timed out"))
                        if (authEpoch.get() != epoch || syncManager.currentUid() != activeUid) return@withLock
                        val existingProfile = existingProfileRes.getOrNull()
                        if (existingProfile != null) {
                            stateStore.applyRemoteProfileIfPresent(existingProfile)
                        }
                    }

                    if (reason == "onStart" || reason == "reconnect") {
                        val profile = withTimeoutOrNull(STARTUP_NETWORK_TIMEOUT_MS) {
                            syncManager.pullProfile(expectedUid = activeUid)
                        }?.getOrNull()
                        if (authEpoch.get() == epoch && syncManager.currentUid() == activeUid && profile != null) {
                            val localUpdatedAt = stateStore.getDailyTargetUpdatedAtMs()
                            val localGoalMins = stateStore.dailyGoalMinutes.value
                            val localHours = localGoalMins / 60f
                            stateStore.applyRemoteProfileIfPresent(profile)
                            if (stateStore.hasSavedDailyTarget() && localUpdatedAt > profile.dailyTargetUpdatedAtMs && syncManager.isOnline()) {
                                syncManager.pushDailyTarget(
                                    dailyTargetHours = localHours,
                                    dailyGoalMinutes = localGoalMins.coerceIn(60, 1200),
                                    updatedAtMs = localUpdatedAt,
                                    expectedUid = activeUid
                                )
                            }
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
            }
        }
    }

    private fun registerConnectivityWatcher() {
        if (networkCallbackRegistered) return
        try {
            val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
            wasOffline = !syncManager.isOnline()
            val callback = object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    val cameBackOnline = wasOffline
                    wasOffline = false
                    runOnUiThread {
                        if (::syncManager.isInitialized && syncManager.currentUid() != null) {
                            if (cameBackOnline || syncManager.hasPendingChangesFor(syncManager.currentUid())) {
                                triggerAutoCloudSync(reason = "reconnect")
                            }
                        }
                    }
                }

                override fun onLost(network: Network) {
                    wasOffline = true
                    runOnUiThread {
                        if (::syncManager.isInitialized) {
                            val uid = syncManager.currentUid()
                            if (uid != null && syncManager.hasPendingChangesFor(uid)) {
                                syncManager.setSyncStatus(CloudSyncStatus.OFFLINE_QUEUED)
                            }
                        }
                    }
                }
            }
            cm.registerDefaultNetworkCallback(callback)
            networkCallback = callback
            networkCallbackRegistered = true
        } catch (_: Throwable) {
        }
    }

    private fun unregisterConnectivityWatcher() {
        if (!networkCallbackRegistered) return
        try {
            val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            val cb = networkCallback
            if (cm != null && cb != null) {
                cm.unregisterNetworkCallback(cb)
            }
        } catch (_: Throwable) {
        } finally {
            networkCallback = null
            networkCallbackRegistered = false
        }
    }

    private fun showAuthFeedback(message: String) {
        adNotice = message
        Toast.makeText(this@MainActivity, message, Toast.LENGTH_LONG).show()
    }

    private fun handleGoogleSignIn() {
        if (authTransitionInProgress.get()) return
        val preAuthUid = syncManager.getLastSignedInUid()
        pendingAuthPreviousUid = preAuthUid
        lifecycleScope.launch {
            val result = syncManager.signInWithGoogle(this@MainActivity)
            if (result.isSuccess) {
                val newUid = result.getOrThrow().uid
                pendingAuthPreviousUid = null
                handleAfterSignIn(newUid, previousUidOverride = preAuthUid)
            } else {
                val err = result.exceptionOrNull()
                when (err) {
                    is CancellationException -> {
                        pendingAuthPreviousUid = null
                    }
                    is LegacyGoogleSignInRequiredException -> {
                        try {
                            val intent = syncManager.getLegacyGoogleSignInIntent(this@MainActivity)
                            legacyGoogleSignInLauncher.launch(intent)
                        } catch (launchErr: Throwable) {
                            pendingAuthPreviousUid = null
                            val msg = syncManager.formatGoogleSignInError(launchErr)
                            syncManager.reportAuthError(msg)
                            showAuthFeedback(msg)
                        }
                    }
                    else -> {
                        pendingAuthPreviousUid = null
                        val msg = err?.localizedMessage?.takeIf { it.isNotBlank() }
                            ?: "Google Sign-In failed. Please try again."
                        syncManager.reportAuthError(msg)
                        showAuthFeedback(msg)
                    }
                }
            }
        }
    }

    private fun handleCompleteUserProfile(
        displayName: String,
        username: String,
        gender: String,
        studyTrack: String,
        dailyGoalHours: Int,
        onDone: (String?) -> Unit
    ) {
        lifecycleScope.launch {
            val prevUser = stateStore.uiState.value.personalization.username
            val res = syncManager.completeUserProfile(
                displayName = displayName,
                rawUsername = username,
                previousUsername = prevUser,
                gender = gender,
                studyTrack = studyTrack,
                dailyGoalHours = dailyGoalHours
            )
            res.onSuccess { claimed ->
                stateStore.saveCompletedProfile(
                    displayName = displayName,
                    username = claimed,
                    gender = gender,
                    studyTrack = studyTrack,
                    dailyGoalHours = dailyGoalHours
                )
                stateStore.flushSave()
                flushCloudSyncNow()
                publishLiveSocialStatus()
                onDone(null)
            }.onFailure { err ->
                onDone(err.localizedMessage ?: "Could not save profile right now.")
            }
        }
    }

    private fun handleUpdateProfileDetails(
        displayName: String,
        gender: String,
        studyTrack: String
    ) {
        stateStore.updateProfileDetails(displayName, gender, studyTrack)
        stateStore.flushSave()
        lifecycleScope.launch {
            runCatching { syncManager.updateDisplayName(displayName) }
            flushCloudSyncNow()
            publishLiveSocialStatus()
        }
    }

    private fun handleEmailSignIn(email: String, password: String) {
        if (authTransitionInProgress.get()) return
        val preAuthUid = syncManager.getLastSignedInUid()
        lifecycleScope.launch {
            val result = syncManager.signInWithEmail(email, password)
            if (result.isSuccess) {
                val newUid = result.getOrThrow().uid
                handleAfterSignIn(newUid, previousUidOverride = preAuthUid)
            } else {
                val msg = result.exceptionOrNull()?.localizedMessage
                    ?: "Could not sign in. Please check your email and password."
                showAuthFeedback(msg)
            }
        }
    }

    private fun handleEmailSignUp(name: String, email: String, password: String) {
        if (authTransitionInProgress.get()) return
        lifecycleScope.launch {
            val result = syncManager.createAccountWithEmail(name, email, password)
            if (result.isSuccess) {
                val newUid = result.getOrThrow().uid
                val epoch = authEpoch.incrementAndGet()
                autoSyncJob?.cancel()
                cloudSyncJob?.cancel()
                socialSyncJob?.cancel()
                authTransitionInProgress.set(true)
                try {
                    authSyncMutex.withLock {
                        if (authEpoch.get() != epoch || syncManager.currentUid() != newUid) return@withLock
                        FocusTimerService.stop(this@MainActivity)
                        FloatingBuddyService.stop(this@MainActivity)
                        NotificationHelper.cancelAwayNudge(this@MainActivity)
                        BlockerStore.setStrictFocusActive(this@MainActivity, false)
                        if (::audioEngine.isInitialized) {
                            audioEngine.stopAmbient()
                        }
                        publicRoomCounts = emptyMap()
                        publicRoomDirectory = emptyList()
                        // Always check Source.SERVER before wiping local data or writing an initial document.
                        val (existingStateRes, existingProfileRes) = coroutineScope {
                            val stDef = async {
                                withTimeoutOrNull(CLOUD_RESTORE_TIMEOUT_MS) {
                                    syncManager.pullState(expectedUid = newUid, silent = true)
                                } ?: Result.failure(IllegalStateException("Server state check timed out"))
                            }
                            val prDef = async {
                                withTimeoutOrNull(CLOUD_RESTORE_TIMEOUT_MS) {
                                    syncManager.pullProfile(expectedUid = newUid)
                                } ?: Result.failure(IllegalStateException("Server profile check timed out"))
                            }
                            stDef.await() to prDef.await()
                        }
                        if (authEpoch.get() != epoch || syncManager.currentUid() != newUid) return@withLock
                        val existingState = existingStateRes.getOrNull()
                        val existingProfile = existingProfileRes.getOrNull()
                        val hasExistingRemote = (existingState != null && !existingState.stateJson.isNullOrBlank()) || existingProfile != null
                        val localHasData = hasMeaningfulStudyData(stateStore.exportRawStateJson())
                        syncManager.setActiveAccountUid(newUid)
                        if (hasExistingRemote) {
                            if (existingState != null && !existingState.stateJson.isNullOrBlank()) {
                                stateStore.applyRemoteCloudState(
                                    remoteJson = existingState.stateJson,
                                    remoteProUnlocked = existingState.proUnlocked,
                                    strictReplace = false
                                )
                            }
                            if (existingProfile != null) {
                                stateStore.applyRemoteProfileIfPresent(existingProfile)
                            }
                            stateStore.markOnboardingSeen()
                            stateStore.flushSave()
                            if (localHasData && syncManager.isOnline()) {
                                syncManager.pushState(
                                    rawStateJson = stateStore.exportRawStateJson(),
                                    proUnlocked = stateStore.uiState.value.personalization.proUnlocked,
                                    silent = true,
                                    expectedUid = newUid
                                )
                            }
                        } else if (existingStateRes.isSuccess && existingProfileRes.isSuccess) {
                            // Keep guest's existing tasks/study hours/settings when creating their new account
                            if (!localHasData) {
                                stateStore.resetLocalStateForAccountSwitch()
                            }
                            if (name.isNotBlank()) {
                                stateStore.updateProfileDetails(
                                    displayName = name.trim(),
                                    gender = "",
                                    studyTrack = ""
                                )
                            }
                            stateStore.markOnboardingSeen()
                            stateStore.flushSave()
                            syncManager.pushState(
                                rawStateJson = stateStore.exportRawStateJson(),
                                proUnlocked = stateStore.uiState.value.personalization.proUnlocked,
                                silent = true,
                                expectedUid = newUid
                            )
                        } else {
                            // Server check failed; keep local state and do NOT overwrite Firestore with empty defaults.
                            stateStore.markOnboardingSeen()
                            stateStore.flushSave()
                        }
                    }
                } finally {
                    authTransitionInProgress.set(false)
                }
            } else {
                val msg = result.exceptionOrNull()?.localizedMessage
                    ?: "Could not create account. Please try again."
                showAuthFeedback(msg)
            }
        }
    }

    private fun handleEmailForgotPassword(email: String) {
        lifecycleScope.launch {
            syncManager.sendPasswordReset(email)
        }
    }

    private fun handleCheckForUpdates() {
        val strings = appStringsFor(stateStore.uiState.value.personalization.languageCode)
        updateNotice = strings.updateChecking
        lifecycleScope.launch {
            try {
                val playResult = updateChecker.tryPlayInAppUpdate(
                    activity = this@MainActivity,
                    launcher = updateFlowLauncher,
                    onDownloaded = { updateChecker.completeDownloadedPlayUpdate() }
                )
                when (playResult) {
                    UpdateCheckResult.PlayUpdateStarted -> return@launch
                    is UpdateCheckResult.UpdateFound -> {
                        availableUpdate = playResult.update
                        return@launch
                    }
                    else -> Unit
                }
                when (val result = updateChecker.checkRemoteManifest(BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE)) {
                    is UpdateCheckResult.UpdateFound -> {
                        availableUpdate = result.update
                    }
                    UpdateCheckResult.UpToDate -> {
                        updateNotice = String.format(strings.moreUpToDateFmt, BuildConfig.VERSION_NAME)
                    }
                    else -> {
                        updateNotice = strings.updateOfflineToast
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                updateNotice = strings.updateOfflineToast
            }
        }
    }

    private fun showRewardFeedback(message: String) {
        adNotice = message
        Toast.makeText(this@MainActivity, message, Toast.LENGTH_SHORT).show()
    }

    private fun handleWatchXpAd() {
        val state = stateStore.uiState.value
        val strings = appStringsFor(state.personalization.languageCode)
        adManager.showRewardedAd(
            onEarned = {
                lifecycleScope.launch(kotlinx.coroutines.Dispatchers.Main.immediate) {
                    try {
                        val gained = stateStore.grantRewardedAdXp(AdManager.REWARD_XP_AMOUNT)
                        if (gained > 0) {
                            stateStore.flushSave()
                            flushCloudSyncNow()
                            showRewardFeedback(String.format(strings.adXpEarnedFmt, gained))
                        } else {
                            showRewardFeedback(
                                String.format(
                                    strings.adWindowCapReachedFmt,
                                    stateStore.uiState.value.xpAdsResetInHours.coerceAtLeast(1)
                                )
                            )
                        }
                    } catch (t: Throwable) {
                        CrashDiagnostic.recordNonFatal(this@MainActivity, "RewardXpAd", t)
                        showRewardFeedback("Could not save XP reward. Please try again.")
                    }
                }
            },
            onNotReady = { runOnUiThread { showRewardFeedback(strings.adNotReadyToast) } },
            onNotCompleted = { runOnUiThread { showRewardFeedback(strings.adNotCompletedToast) } }
        )
    }

    private fun handleWatchFreezeAd() {
        val state = stateStore.uiState.value
        val strings = appStringsFor(state.personalization.languageCode)
        adManager.showRewardedAd(
            onEarned = {
                runOnUiThread {
                    try {
                        if (stateStore.grantRewardedStreakFreeze()) {
                            stateStore.flushSave()
                            flushCloudSyncNow()
                            showRewardFeedback(strings.adFreezeEarned)
                        } else {
                            val currentShields = stateStore.uiState.value.insights.streakFreezes
                            val msg = if (currentShields >= StudyFlowStateStore.MAX_STREAK_SHIELDS) {
                                "Streak Shield inventory is full (${currentShields}/${StudyFlowStateStore.MAX_STREAK_SHIELDS})."
                            } else {
                                strings.adDailyCapReached
                            }
                            showRewardFeedback(msg)
                        }
                    } catch (t: Throwable) {
                        CrashDiagnostic.recordNonFatal(this, "RewardFreezeAd", t)
                        showRewardFeedback("Could not save Streak Shield reward. Please try again.")
                    }
                }
            },
            onNotReady = { runOnUiThread { showRewardFeedback(strings.adNotReadyToast) } },
            onNotCompleted = { runOnUiThread { showRewardFeedback(strings.adNotCompletedToast) } }
        )
    }

    private fun handleWatchDoubleXpAd() {
        val state = stateStore.uiState.value
        val strings = appStringsFor(state.personalization.languageCode)
        val summary = state.lastCompletedSession ?: return
        if (!summary.counted || summary.doubledXp) return
        adManager.showDoubleSessionXpAd(
            onEarned = {
                runOnUiThread {
                    try {
                        val bonus = stateStore.doubleCompletedSessionXp()
                        if (bonus > 0) {
                            stateStore.flushSave()
                            flushCloudSyncNow()
                            showRewardFeedback(String.format(strings.adDoubleXpEarnedFmt, bonus))
                        } else {
                            showRewardFeedback("Session XP was already doubled.")
                        }
                    } catch (t: Throwable) {
                        CrashDiagnostic.recordNonFatal(this, "RewardDoubleXpAd", t)
                        showRewardFeedback("Could not save bonus XP. Please try again.")
                    }
                }
            },
            onNotReady = { runOnUiThread { showRewardFeedback(strings.adNotReadyToast) } },
            onNotCompleted = { runOnUiThread { showRewardFeedback(strings.adNotCompletedToast) } }
        )
    }

    private fun handleSignOut() {
        if (!authTransitionInProgress.compareAndSet(false, true)) return
        authEpoch.incrementAndGet()
        autoSyncJob?.cancel()
        cloudSyncJob?.cancel()
        socialSyncJob?.cancel()
        lifecycleScope.launch {
            try {
                authSyncMutex.withLock {
                    val oldUid = syncManager.currentUid()
                    val shouldFlush = oldUid != null &&
                        syncManager.isOnline() &&
                        syncManager.hasPendingChangesFor(oldUid)
                    if (shouldFlush && oldUid != null) {
                        val oldJson = stateStore.exportRawStateJson()
                        val oldPro = stateStore.uiState.value.personalization.proUnlocked
                        val flushRes = withTimeoutOrNull(SIGN_OUT_FLUSH_TIMEOUT_MS) {
                            syncManager.pushState(
                                rawStateJson = oldJson,
                                proUnlocked = oldPro,
                                silent = true,
                                expectedUid = oldUid
                            )
                        }
                        if (flushRes == null || flushRes.isFailure) {
                            Toast.makeText(
                                this@MainActivity,
                                "Signed out before all local changes finished syncing.",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }

                    syncManager.signOut()

                    FocusTimerService.stop(this@MainActivity)
                    FloatingBuddyService.stop(this@MainActivity)
                    NotificationHelper.cancelAwayNudge(this@MainActivity)
                    BlockerStore.setStrictFocusActive(this@MainActivity, false)
                    if (::audioEngine.isInitialized) {
                        audioEngine.stopAmbient()
                    }
                    publicRoomCounts = emptyMap()
                    publicRoomDirectory = emptyList()
                    stateStore.resetForSignOut(keepLanguage = true)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
            } finally {
                authTransitionInProgress.set(false)
            }
        }
    }

    private fun handleDeleteAccount(reauthPassword: String? = null) {
        if (!authTransitionInProgress.compareAndSet(false, true)) return
        authEpoch.incrementAndGet()
        autoSyncJob?.cancel()
        cloudSyncJob?.cancel()
        socialSyncJob?.cancel()
        val currentUsername = stateStore.uiState.value.personalization.username
        lifecycleScope.launch {
            try {
                authSyncMutex.withLock {
                    var googleIdToken: String? = null
                    if (syncManager.requiresGoogleReauthForDelete()) {
                        val reauthRes = syncManager.requestGoogleIdTokenForReauth(this@MainActivity)
                        if (reauthRes.isFailure) {
                            val errMsg = reauthRes.exceptionOrNull()?.localizedMessage
                                ?: "Google verification cancelled. Your account was not deleted."
                            Toast.makeText(this@MainActivity, errMsg, Toast.LENGTH_LONG).show()
                            return@withLock
                        }
                        googleIdToken = reauthRes.getOrNull()
                    }

                    val result = syncManager.deleteCurrentUserAccount(
                        username = currentUsername,
                        reauthPassword = reauthPassword,
                        googleIdToken = googleIdToken
                    )
                    if (result.isSuccess) {
                        FocusTimerService.stop(this@MainActivity)
                        FloatingBuddyService.stop(this@MainActivity)
                        NotificationHelper.cancelAwayNudge(this@MainActivity)
                        BlockerStore.setStrictFocusActive(this@MainActivity, false)
                        if (::audioEngine.isInitialized) {
                            audioEngine.stopAmbient()
                        }
                        publicRoomCounts = emptyMap()
                        publicRoomDirectory = emptyList()
                        stateStore.resetForDeletedAccount()
                        Toast.makeText(
                            this@MainActivity,
                            "Your StudyFlow account and cloud data have been permanently deleted.",
                            Toast.LENGTH_LONG
                        ).show()
                    } else {
                        val errMsg = result.exceptionOrNull()?.localizedMessage
                            ?: "Account deletion failed. Your account was not removed."
                        Toast.makeText(this@MainActivity, errMsg, Toast.LENGTH_LONG).show()
                    }
                }
            } finally {
                authTransitionInProgress.set(false)
            }
        }
    }

    private fun publishLiveSocialStatus() {
        if (!::syncManager.isInitialized || authTransitionInProgress.get()) return
        val activeUid = syncManager.currentUid() ?: return
        val epoch = authEpoch.get()
        val st = stateStore.uiState.value
        val weekMins = st.insights.thisWeekReport.totalMinutes
        val studying = st.timer.isRunning && st.timer.mode != com.mayank.studyflow.data.TimerMode.BREAK
        val roomId = (st.studyRoom?.roomId?.takeIf { it.isNotBlank() }
            ?: st.studyRoom?.code
            ?: stateStore.getSavedStudyRoomCode())
            .trim().uppercase()
        socialSyncJob = lifecycleScope.launch {
            if (authEpoch.get() != epoch || authTransitionInProgress.get() || syncManager.currentUid() != activeUid) {
                return@launch
            }
            syncManager.publishLeaderboardSummary(
                username = st.personalization.username,
                examTag = st.personalization.examTag,
                todayMinutes = st.todayMinutes,
                weekMinutes = weekMins,
                streakDays = st.streakDays,
                isStudying = studying
            )
            if (roomId.length in 4..12 && authEpoch.get() == epoch && syncManager.currentUid() == activeUid) {
                syncManager.updateMyRoomMemberStatus(
                    roomCode = roomId,
                    username = st.personalization.username,
                    weekMinutes = weekMins,
                    todayMinutes = st.todayMinutes,
                    streakDays = st.streakDays,
                    isStudying = studying
                )
            }
        }
    }

    private fun handleRefreshLeaderboard() {
        if (!::syncManager.isInitialized || authTransitionInProgress.get()) return
        val activeUid = syncManager.currentUid() ?: return
        val epoch = authEpoch.get()
        lifecycleScope.launch {
            publishLiveSocialStatus()
            val todayList = syncManager.fetchTodayLeaderboard(50L).getOrNull().orEmpty()
            val weekList = syncManager.fetchWeekLeaderboard(50L).getOrNull().orEmpty()
            if (authEpoch.get() != epoch || authTransitionInProgress.get() || syncManager.currentUid() != activeUid) {
                return@launch
            }
            val merged = linkedMapOf<String, com.mayank.studyflow.data.LeaderboardEntry>()
            weekList.forEach { merged[it.uid] = it }
            todayList.forEach { entry ->
                val existing = merged[entry.uid]
                merged[entry.uid] = if (existing == null) {
                    entry
                } else {
                    existing.copy(
                        todayMinutes = maxOf(existing.todayMinutes, entry.todayMinutes),
                        weekMinutes = maxOf(existing.weekMinutes, entry.weekMinutes),
                        dayKey = entry.dayKey.ifBlank { existing.dayKey },
                        weekKey = entry.weekKey.ifBlank { existing.weekKey }
                    )
                }
            }
            stateStore.updateLeaderboardEntries(merged.values.toList())
            val rankIdx = weekList.indexOfFirst { it.uid == activeUid }
            if (rankIdx >= 0) {
                stateStore.updateBestGlobalRank(rankIdx + 1)
            }
        }
    }

    private fun handleClaimUsername(rawUsername: String, rawExamTag: String, onDone: (String?) -> Unit) {
        lifecycleScope.launch {
            stateStore.setExamTag(rawExamTag)
            val res = syncManager.claimUsername(
                rawUsername = rawUsername,
                previousUsername = stateStore.uiState.value.personalization.username
            )
            if (res.isSuccess) {
                val claimed = res.getOrThrow()
                stateStore.setUsername(claimed)
                publishLiveSocialStatus()
                onDone(null)
            } else {
                onDone(res.exceptionOrNull()?.localizedMessage ?: "Could not save @username.")
            }
        }
    }

    private fun handleCreateRoom(roomName: String, onDone: (String?) -> Unit) {
        handleCreateRoomConfig(
            config = RoomCreateConfig(name = roomName, isPublic = false, maxCapacity = 20, companionsEnabled = false),
            onDone = onDone
        )
    }

    private fun handleCreateRoomConfig(config: RoomCreateConfig, onDone: (String?) -> Unit) {
        lifecycleScope.launch {
            val st = stateStore.uiState.value
            val res = withTimeoutOrNull(ROOM_ACTION_TIMEOUT_MS) {
                syncManager.createStudyRoom(
                    config = config,
                    username = st.personalization.username,
                    weekMinutes = st.insights.thisWeekReport.totalMinutes,
                    todayMinutes = st.todayMinutes,
                    streakDays = st.streakDays,
                    isStudying = st.timer.isRunning && st.timer.mode != TimerMode.BREAK
                )
            } ?: Result.failure(IllegalStateException("Timed out creating room. Check your internet connection."))
            if (res.isSuccess) {
                val room = res.getOrThrow()
                stateStore.updateStudyRoom(room)
                stateStore.markCircleJoined(room.roomId)
                attachRealtimeListeners()
                handleRefreshPublicRooms()
                onDone(null)
            } else {
                onDone(res.exceptionOrNull()?.localizedMessage ?: "Could not create room.")
            }
        }
    }

    private fun handleJoinRoom(code: String, onDone: (String?) -> Unit) {
        lifecycleScope.launch {
            val st = stateStore.uiState.value
            val res = withTimeoutOrNull(ROOM_ACTION_TIMEOUT_MS) {
                syncManager.joinStudyRoom(
                    rawCode = code,
                    username = st.personalization.username,
                    weekMinutes = st.insights.thisWeekReport.totalMinutes,
                    todayMinutes = st.todayMinutes,
                    streakDays = st.streakDays,
                    isStudying = st.timer.isRunning && st.timer.mode != TimerMode.BREAK
                )
            } ?: Result.failure(IllegalStateException("Timed out joining room. Check your internet connection."))
            if (res.isSuccess) {
                val room = res.getOrThrow()
                stateStore.updateStudyRoom(room)
                stateStore.markCircleJoined(room.roomId)
                attachRealtimeListeners()
                onDone(null)
            } else {
                onDone(res.exceptionOrNull()?.localizedMessage ?: "Could not join room.")
            }
        }
    }

    private fun handleRefreshPublicRooms() {
        if (!::syncManager.isInitialized) return
        lifecycleScope.launch {
            val dir = syncManager.fetchPublicRoomsDirectory()
            publicRoomDirectory = dir
            publicRoomCounts = dir.associate { it.code to (it.realMemberCount to it.realFocusingCount) }
        }
    }

    private fun handleJoinPublicRoom(
        spec: com.mayank.studyflow.data.CuratedFocusRoomSpec,
        onDone: (String?) -> Unit
    ) {
        lifecycleScope.launch {
            val st = stateStore.uiState.value
            val res = withTimeoutOrNull(ROOM_ACTION_TIMEOUT_MS) {
                syncManager.joinOrCreatePublicRoom(
                    spec = spec,
                    username = st.personalization.username,
                    weekMinutes = st.insights.thisWeekReport.totalMinutes,
                    todayMinutes = st.todayMinutes,
                    streakDays = st.streakDays,
                    isStudying = st.timer.isRunning && st.timer.mode != TimerMode.BREAK
                )
            } ?: Result.failure(IllegalStateException("Timed out joining Focus Room. Check your internet connection."))
            if (res.isSuccess) {
                val room = res.getOrThrow()
                stateStore.updateStudyRoom(room)
                stateStore.markCircleJoined(room.roomId)
                attachRealtimeListeners()
                onDone(null)
            } else {
                onDone(res.exceptionOrNull()?.localizedMessage ?: "Could not join Focus Room.")
            }
        }
    }

    private fun handleUpdateRoomAdmin(
        roomId: String,
        update: RoomAdminUpdate,
        onDone: (String?) -> Unit
    ) {
        lifecycleScope.launch {
            val res = syncManager.updateRoomAdminSettings(roomId, update)
            if (res.isSuccess) {
                stateStore.updateStudyRoom(res.getOrThrow())
                handleRefreshPublicRooms()
                onDone(null)
            } else {
                onDone(res.exceptionOrNull()?.localizedMessage ?: "Could not update room settings.")
            }
        }
    }

    private fun handleRemoveRoomMember(
        roomId: String,
        targetUid: String,
        onDone: (String?) -> Unit
    ) {
        lifecycleScope.launch {
            val res = syncManager.removeRoomMember(roomId, targetUid)
            if (res.isSuccess) {
                handleRefreshRoom()
                onDone(null)
            } else {
                onDone(res.exceptionOrNull()?.localizedMessage ?: "Could not remove member.")
            }
        }
    }

    private fun handleSendRoomReaction(
        roomId: String,
        reaction: RoomReactionType,
        onDone: (String?) -> Unit
    ) {
        lifecycleScope.launch {
            val res = syncManager.sendSilentReaction(
                roomId = roomId,
                reaction = reaction,
                fromUsername = stateStore.uiState.value.personalization.username
            )
            if (res.isSuccess) {
                val event = res.getOrThrow()
                val cur = stateStore.uiState.value.studyRoom
                if (cur != null && cur.roomId.equals(roomId, ignoreCase = true)) {
                    stateStore.updateStudyRoom(cur.copy(lastReaction = event))
                }
                onDone(null)
            } else {
                onDone(res.exceptionOrNull()?.localizedMessage)
            }
        }
    }

    private fun handleRefreshRoom() {
        if (!::syncManager.isInitialized || authTransitionInProgress.get()) return
        val activeUid = syncManager.currentUid() ?: return
        val epoch = authEpoch.get()
        val roomId = stateStore.uiState.value.studyRoom?.roomId?.takeIf { it.isNotBlank() }
            ?: stateStore.uiState.value.studyRoom?.code
            ?: stateStore.getSavedStudyRoomCode()
        if (roomId.length !in 4..12) return
        lifecycleScope.launch {
            val loaded = syncManager.fetchStudyRoom(roomId).getOrNull()
            if (authEpoch.get() != epoch || authTransitionInProgress.get() || syncManager.currentUid() != activeUid) {
                return@launch
            }
            if (loaded != null) {
                stateStore.updateStudyRoom(loaded)
            }
        }
    }

    private fun handleNudgeMember(targetUid: String, onDone: (String?) -> Unit) {
        val roomId = stateStore.uiState.value.studyRoom?.roomId?.takeIf { it.isNotBlank() }
            ?: stateStore.uiState.value.studyRoom?.code
            ?: return
        lifecycleScope.launch {
            val res = syncManager.sendNudge(
                roomCode = roomId,
                targetUid = targetUid,
                fromUsername = stateStore.uiState.value.personalization.username
            )
            if (res.isSuccess) {
                handleRefreshRoom()
                onDone(null)
            } else {
                onDone(res.exceptionOrNull()?.localizedMessage ?: "Could not nudge right now.")
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val action = intent.action
        if (action == ACTION_SHORTCUT_START_25M || action == ACTION_SHORTCUT_QUICK_ADD_TASK) {
            if (::stateStore.isInitialized) {
                executeShortcutAction(action)
            } else {
                pendingShortcutAction = action
            }
        }
        val route = intent.getStringExtra(NotificationHelper.EXTRA_ACTION_ROUTE)
            ?.trim()
            ?.takeIf { it.isNotBlank() }
        if (route != null) {
            pendingActionRoute = route
        }
    }

    private fun executeShortcutAction(action: String) {
        when (action) {
            ACTION_SHORTCUT_START_25M -> {
                stateStore.selectTab(StudyTab.TIMER)
                stateStore.selectTimerMode(TimerMode.FOCUS)
                stateStore.setFocusDurationMinutes(25, persistNow = true)
                stateStore.startOrResumeTimer()
                stateStore.setFullscreen(true)
                syncTimerForegroundService()
                publishLiveSocialStatus()
            }
            ACTION_SHORTCUT_QUICK_ADD_TASK -> {
                stateStore.selectTab(StudyTab.TASKS)
                quickAddFocusTrigger++
            }
        }
    }

    private fun syncTimerForegroundService() {
        if (!::stateStore.isInitialized) return
        val st = stateStore.uiState.value
        val t = st.timer
        BlockerStore.setStrictFocusActive(
            this,
            t.isRunning && t.mode != TimerMode.BREAK && t.strictModeEnabled
        )
        if (!t.isRunning) {
            FocusTimerService.stop(this)
            return
        }
        val strings = appStringsFor(st.personalization.languageCode)
        val modeLabel = when (t.mode) {
            TimerMode.FOCUS -> strings.timerNotifFocus
            TimerMode.BREAK -> strings.timerNotifBreak
            TimerMode.COUNT_UP -> strings.timerNotifCountUp
        }
        val taskSuffix = t.selectedTaskTitle?.takeIf { it.isNotBlank() }?.let { " · $it" }.orEmpty()
        val endEpochMs = stateStore.getPersistedTimerEndEpochMs().takeIf { it > 0L }
            ?: (System.currentTimeMillis() + t.remainingSeconds.coerceAtLeast(1) * 1_000L)
        val startEpochMs = stateStore.getPersistedTimerStartEpochMs().takeIf { it > 0L }
            ?: (System.currentTimeMillis() - t.elapsedSeconds.coerceAtLeast(0) * 1_000L)
        FocusTimerService.startOrUpdate(
            context = this,
            title = modeLabel + taskSuffix,
            content = strings.timerNotifOpen,
            endEpochMs = endEpochMs,
            startEpochMs = startEpochMs,
            isCountUp = t.mode == TimerMode.COUNT_UP
        )
    }

    private fun handleCompletedSessionSideEffects(fireNotification: Boolean) {
        FocusTimerService.stop(this)
        FloatingBuddyService.stop(this)
        BlockerStore.setStrictFocusActive(this, false)
        val st = stateStore.uiState.value
        val t = st.timer
        val summary = st.lastCompletedSession
        if (summary != null && summary.counted) {
            BlockerStore.creditEarnedFocusMinutes(this, summary.minutesCompleted)
            stateStore.evaluateDailyRecoveryAndComeback()
            if (!t.soundMuted && ::audioEngine.isInitialized) {
                audioEngine.playChime(t.chimeTone)
            }
            if (fireNotification) {
                val strings = appStringsFor(st.personalization.languageCode)
                NotificationHelper.showNotification(
                    context = this,
                    title = strings.timerNotifCompleteTitle,
                    body = strings.timerNotifCompleteBodyFmt.format(summary.minutesCompleted),
                    tag = "timer_complete_${System.currentTimeMillis()}",
                    channelId = StudyFlowApp.CHANNEL_ALERTS
                )
            }
        }
        syncStreakShieldReminder()
        stateStore.flushSave()
        StudyFlowWidgetUpdater.updateAllWidgets(this)
        flushCloudSyncNow()
    }

    private fun syncStreakShieldReminder() {
        if (!::stateStore.isInitialized) return
        val st = stateStore.uiState.value
        val strings = appStringsFor(st.personalization.languageCode)
        NotificationHelper.scheduleStreakShieldReminder(
            context = this,
            streakDays = st.streakDays,
            todayMinutes = st.todayMinutes,
            title = strings.streakShieldTitle,
            body = strings.streakShieldBodyFmt.format(st.streakDays)
        )
    }

    private fun flushCloudSyncNow() {
        if (!::stateStore.isInitialized || !::syncManager.isInitialized) return
        if (authTransitionInProgress.get()) return
        val activeUid = syncManager.currentUid() ?: return
        if (!syncManager.hasPendingChangesFor(activeUid)) return
        val epoch = authEpoch.get()
        autoSyncJob?.cancel()
        lifecycleScope.launch {
            try {
                authSyncMutex.withLock {
                    if (authEpoch.get() != epoch || authTransitionInProgress.get()) return@withLock
                    if (syncManager.currentUid() != activeUid) return@withLock
                    if (!syncManager.hasPendingChangesFor(activeUid)) return@withLock
                    val snapshotMutationMs = syncManager.getLastLocalMutationMs()
                    val rawJson = stateStore.exportRawStateJson()
                    val pro = stateStore.uiState.value.personalization.proUnlocked
                    syncManager.pushState(
                        rawStateJson = rawJson,
                        proUnlocked = pro,
                        silent = true,
                        expectedUid = activeUid,
                        pushedMutationMs = snapshotMutationMs
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
            }
        }
    }

    override fun onPause() {
        if (::stateStore.isInitialized) {
            stateStore.flushSave()
            syncStreakShieldReminder()
            flushCloudSyncNow()
        }
        super.onPause()
    }

    override fun onStop() {
        super.onStop()
        if (::audioEngine.isInitialized) {
            audioEngine.stopPreview()
        }
        unregisterConnectivityWatcher()
        detachRealtimeListeners()
        cloudSyncJob?.cancel()
        if (::stateStore.isInitialized) {
            stateStore.flushSave()
            syncStreakShieldReminder()
            flushCloudSyncNow()
            val t = stateStore.uiState.value.timer
            if (t.isRunning && t.mode != TimerMode.BREAK) {
                leftAppAtMs = System.currentTimeMillis()
                val strings = appStringsFor(stateStore.uiState.value.personalization.languageCode)
                NotificationHelper.scheduleAwayNudge(
                    context = this,
                    title = strings.wbNotifTitle,
                    body = strings.wbNotifBody,
                    delayMs = 15_000L
                )
            }
            if (t.isRunning) {
                syncTimerForegroundService()
            }
            val p = stateStore.uiState.value.personalization
            if (t.isRunning && t.mode != TimerMode.BREAK && p.floatingBuddyEnabled && PermissionsHelper.hasOverlay(this)) {
                FloatingBuddyService.startOrUpdate(
                    context = this,
                    isRunning = true,
                    isCountUp = t.mode == TimerMode.COUNT_UP,
                    strictModeEnabled = t.strictModeEnabled,
                    totalSeconds = t.activeTargetMinutes * 60,
                    remainingSeconds = t.remainingSeconds,
                    elapsedSeconds = t.elapsedSeconds,
                    endEpochMs = stateStore.getPersistedTimerEndEpochMs(),
                    startEpochMs = stateStore.getPersistedTimerStartEpochMs(),
                    skinId = p.equippedSkinId,
                    isDark = stateStore.uiState.value.isDarkTheme
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        FloatingBuddyService.stop(this)
        NotificationHelper.cancelAwayNudge(this)
        if (::syncManager.isInitialized) {
            registerConnectivityWatcher()
            lifecycleScope.launch(Dispatchers.IO) {
                try {
                    attachRealtimeListeners()
                } catch (_: Throwable) {
                }
            }
            if (syncManager.currentUid() != null) {
                triggerAutoCloudSync(reason = "onStart")
            }
            refreshRemoteAnnouncement()
        }
        if (::stateStore.isInitialized && leftAppAtMs > 0L) {
            val awayMs = System.currentTimeMillis() - leftAppAtMs
            leftAppAtMs = 0L
            val t = stateStore.uiState.value.timer
            val strictLocked = t.strictModeEnabled && t.isRunning && t.mode != TimerMode.BREAK
            if (awayMs >= 15_000L && t.isRunning && t.mode != TimerMode.BREAK && !strictLocked) {
                stateStore.setWelcomeBackPrompt(true)
            }
        }
    }

    private fun refreshRemoteAnnouncement() {
        val now = SystemClock.elapsedRealtime()
        if (lastAnnouncementFetchMs != 0L && now - lastAnnouncementFetchMs < 60_000L) return
        lastAnnouncementFetchMs = now
        lifecycleScope.launch {
            try {
                val ann = syncManager.fetchRemoteAnnouncement()
                remoteAnnouncement = ann?.takeUnless { syncManager.isAnnouncementDismissed(it.id) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                // Silent offline/error fallback
            }
        }
    }

    override fun onResume() {
        super.onResume()
        FloatingBuddyService.stop(this)
        if (::adManager.isInitialized) {
            adManager.ensurePreloaded()
        }
        if (::stateStore.isInitialized) {
            stateStore.ensureTodayBucket()
            stateStore.evaluateDailyRecoveryAndComeback()
            val frictionXp = BlockerStore.consumePendingFrictionXp(this)
            if (frictionXp > 0) {
                stateStore.grantCalmFrictionXp(frictionXp)
            }
            stateStore.refreshReminderCount()
            stateStore.syncNotificationPermission(NotificationHelper.hasNotificationPermission(this))
            val completedWhileClosed = stateStore.reconcileTimerFromClock()
            if (completedWhileClosed) {
                handleCompletedSessionSideEffects(fireNotification = true)
            } else if (stateStore.uiState.value.timer.isRunning) {
                stateStore.setFullscreen(true)
                syncTimerForegroundService()
                val completed = stateStore.tickTimer()
                if (completed) {
                    handleCompletedSessionSideEffects(fireNotification = false)
                }
            }
            syncStreakShieldReminder()
            lifecycleScope.launch(Dispatchers.IO) {
                try {
                    stateStore.flushSave()
                    StudyFlowWidgetUpdater.updateAllWidgets(applicationContext)
                } catch (_: Throwable) {
                }
            }
            if (::syncManager.isInitialized) {
                if (syncManager.currentUid() != syncManager.accountState.value.uid) {
                    syncManager.refreshSessionState()
                }
                val activeUid = syncManager.currentUid()
                val epoch = authEpoch.get()
                if (activeUid != null && !authTransitionInProgress.get()) {
                    lifecycleScope.launch(Dispatchers.IO) {
                        val nudge = withTimeoutOrNull(STARTUP_NETWORK_TIMEOUT_MS) {
                            syncManager.fetchIncomingNudge().getOrNull()
                        }
                        if (authEpoch.get() == epoch && !authTransitionInProgress.get() &&
                            syncManager.currentUid() == activeUid && nudge != null
                        ) {
                            withContext(Dispatchers.Main) {
                                stateStore.setIncomingNudge(nudge)
                            }
                        }
                    }
                    handleRefreshRoom()
                }
            }
            if (::updateChecker.isInitialized) {
                updateChecker.resumeIfDownloaded {
                    updateChecker.completeDownloadedPlayUpdate()
                }
            }
        }
    }

    private fun attachRealtimeListeners() {
        if (!::syncManager.isInitialized || !::stateStore.isInitialized) return
        val roomId = (stateStore.uiState.value.studyRoom?.roomId?.takeIf { it.isNotBlank() }
            ?: stateStore.uiState.value.studyRoom?.code
            ?: stateStore.getSavedStudyRoomCode())
            .trim().uppercase()
        synchronized(listenerLock) {
            if (isFinishing || isDestroyed) return
            if (liveCounterListener == null) {
                liveCounterListener = syncManager.observeLiveFocusingCount { snapshot ->
                    stateStore.setLivePresence(snapshot)
                }
            }
            if (roomId.length in 4..12 && (roomListener == null || observedRoomCode != roomId)) {
                roomListener?.remove()
                observedRoomCode = roomId
                roomListener = syncManager.observeStudyRoom(roomId) { room ->
                    if (room != null) {
                        stateStore.updateStudyRoom(room)
                    }
                }
            }
        }
    }

    private fun detachRealtimeListeners() {
        synchronized(listenerLock) {
            liveCounterListener?.remove()
            liveCounterListener = null
            roomListener?.remove()
            roomListener = null
            observedRoomCode = null
        }
    }

    override fun onDestroy() {
        unregisterConnectivityWatcher()
        detachRealtimeListeners()
        autoSyncJob?.cancel()
        cloudSyncJob?.cancel()
        socialSyncJob?.cancel()
        FloatingBuddyService.stop(this)
        if (floatingBuddyReceiverRegistered) {
            runCatching { unregisterReceiver(floatingBuddyPauseReceiver) }
            floatingBuddyReceiverRegistered = false
        }
        if (::updateChecker.isInitialized) {
            updateChecker.release()
        }
        if (::audioEngine.isInitialized) {
            audioEngine.release()
        }
        if (::adManager.isInitialized) {
            adManager.onDestroy()
        }
        if (::syncManager.isInitialized) {
            syncManager.release()
        }
        super.onDestroy()
    }

    companion object {
        private const val AUTO_SYNC_DEBOUNCE_MS = 1_200L
        private const val SIGN_OUT_FLUSH_TIMEOUT_MS = 4_000L
        private const val STARTUP_NETWORK_TIMEOUT_MS = 6_000L
        private const val CLOUD_RESTORE_TIMEOUT_MS = 12_000L
        private const val ROOM_ACTION_TIMEOUT_MS = 10_000L
        const val ACTION_SHORTCUT_START_25M = "com.mayank.studyflow.ACTION_SHORTCUT_START_25M"
        const val ACTION_SHORTCUT_QUICK_ADD_TASK = "com.mayank.studyflow.ACTION_SHORTCUT_QUICK_ADD_TASK"
    }
}
