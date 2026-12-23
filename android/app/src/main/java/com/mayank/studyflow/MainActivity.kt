package com.mayank.studyflow

import android.Manifest
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.mayank.studyflow.audio.StudyFlowAudioEngine
import com.mayank.studyflow.data.AmbientSound
import com.mayank.studyflow.data.FirebaseSyncManager
import com.mayank.studyflow.data.StudyFlowStateStore
import com.mayank.studyflow.ui.StudyFlowAppRoot
import com.mayank.studyflow.ui.theme.appStringsFor
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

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
    private var autoSyncJob: Job? = null
    private var adsReady by mutableStateOf(false)
    private var availableUpdate by mutableStateOf<AvailableUpdate?>(null)
    private var updateNotice by mutableStateOf<String?>(null)
    private var adNotice by mutableStateOf<String?>(null)
    private var requestedNotifAfterOnboarding = false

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

        // Auto-push local mutations to Firestore with a 3-second debounce when signed in
        stateStore.onLocalDataMutated = {
            try {
                if (syncManager.accountState.value.isSignedIn) {
                    autoSyncJob?.cancel()
                    autoSyncJob = lifecycleScope.launch {
                        try {
                            delay(3_000L)
                            syncManager.pushState(
                                rawStateJson = stateStore.exportRawStateJson(),
                                proUnlocked = stateStore.uiState.value.personalization.proUnlocked,
                                silent = true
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

        try {
            enableEdgeToEdge(
                statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
                navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
            )
        } catch (_: Throwable) {
        }

        setContent {
            val uiState by stateStore.uiState.collectAsStateWithLifecycle()
            var showSplash by rememberSaveable { mutableStateOf(true) }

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

            // Auto-request Android 13+ POST_NOTIFICATIONS once after onboarding completes
            LaunchedEffect(showSplash, uiState.personalization.hasSeenOnboarding) {
                if (!showSplash && uiState.personalization.hasSeenOnboarding && !requestedNotifAfterOnboarding) {
                    requestedNotifAfterOnboarding = true
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        !NotificationHelper.hasNotificationPermission(this@MainActivity)
                    ) {
                        try {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } catch (_: Throwable) {
                        }
                    }
                }
            }

            // Keep system status/navigation bar icons legible across Dark & Light mode (and dark fullscreen)
            DisposableEffect(uiState.isDarkTheme, uiState.timer.isFullscreen) {
                try {
                    val forceLightIcons = uiState.isDarkTheme || uiState.timer.isFullscreen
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
                        val t = stateStore.uiState.value.timer
                        if (!t.soundMuted) {
                            audioEngine.playChime(t.chimeTone)
                        }
                        break
                    }
                    delay(250L)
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
                state = uiState,
                showSplash = showSplash,
                onSplashFinished = { showSplash = false },
                onSelectTab = { tab ->
                    val changed = tab != stateStore.uiState.value.activeTab
                    stateStore.selectTab(tab)
                    if (changed) {
                        val t = stateStore.uiState.value.timer
                        if (!t.soundMuted && ::audioEngine.isInitialized) {
                            audioEngine.playUiClick()
                        }
                        adManager.onTabSwitched(
                            isTimerRunning = t.isRunning,
                            isFullscreen = t.isFullscreen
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
                onStartOrResumeTimer = { stateStore.startOrResumeTimer() },
                onPauseTimer = { stateStore.pauseTimer() },
                onResetTimer = { stateStore.resetTimer() },
                onFinishCountUp = {
                    stateStore.finishCountUpSessionEarly()
                    val summary = stateStore.uiState.value.lastCompletedSession
                    val t = stateStore.uiState.value.timer
                    if (summary != null && summary.counted && !t.soundMuted) {
                        audioEngine.playChime(t.chimeTone)
                    }
                },
                onEndAndSaveSession = {
                    stateStore.endAndSaveActiveSession()
                    val summary = stateStore.uiState.value.lastCompletedSession
                    val t = stateStore.uiState.value.timer
                    if (summary != null && summary.counted && !t.soundMuted) {
                        audioEngine.playChime(t.chimeTone)
                    }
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
                onToggleAutoFullscreen = { enabled -> stateStore.setAutoFullscreenOnStart(enabled) },
                onToggleSoundMuted = { stateStore.toggleSoundMuted() },
                onStartBreakAfterComplete = { stateStore.startBreakAfterComplete() },
                onDismissSessionComplete = {
                    stateStore.dismissSessionComplete()
                    val t = stateStore.uiState.value.timer
                    adManager.maybeShowBreakInterstitial(
                        isTimerRunning = t.isRunning,
                        isFullscreen = t.isFullscreen
                    )
                },
                onApplyStreakFreeze = { stateStore.applyStreakFreeze() },
                onUpdateGoalTitle = { title -> stateStore.updateDailyGoalTitle(title) },
                onLogQuickMinutes = { mins -> stateStore.logQuickFocusMinutes(mins) },
                onSaveTask = { existingId, title, subjectId, priority, duration, due ->
                    stateStore.saveTask(existingId, title, subjectId, priority, duration, due)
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
                onSaveExam = { existingId, name, colorHex, examDateKey, targetNotes, dailyReminderEnabled ->
                    stateStore.saveExam(
                        existingId = existingId,
                        name = name,
                        colorHex = colorHex,
                        examDateKey = examDateKey,
                        targetNotes = targetNotes,
                        dailyReminderEnabled = dailyReminderEnabled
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
                onPurchaseStreakFreeze = { stateStore.purchaseStreakFreeze() },
                onSelectLanguage = { code -> stateStore.setLanguage(code) },
                onToggleHaptics = { enabled -> stateStore.setHapticsEnabled(enabled) },
                onUnlockCustomization = { category, itemId, costXp ->
                    stateStore.unlockCustomization(category, itemId, costXp)
                },
                onUnlockAllLooks = {
                    stateStore.unlockAllLooks()
                    if (syncManager.accountState.value.isSignedIn) {
                        lifecycleScope.launch {
                            syncManager.pushState(
                                rawStateJson = stateStore.exportRawStateJson(),
                                proUnlocked = true,
                                silent = true
                            )
                        }
                    }
                },
                onGoogleSignIn = { handleGoogleSignIn() },
                onEmailSignIn = { email, password -> handleEmailSignIn(email, password) },
                onEmailSignUp = { name, email, password -> handleEmailSignUp(name, email, password) },
                onEmailForgotPassword = { email -> handleEmailForgotPassword(email) },
                onSyncNow = { handleManualSyncNow() },
                onSignOut = { handleSignOut() },
                onDeleteAccount = { handleDeleteAccount() },
                onCompleteOnboardingSetup = { hours, tags ->
                    stateStore.completeOnboardingSetup(hours, tags)
                },
                onMarkOnboardingSeen = { stateStore.markOnboardingSeen() },
                onMarkTourCompleted = { stateStore.markTourCompleted() },
                onStart25mSprint = {
                    stateStore.selectTimerMode(com.mayank.studyflow.data.TimerMode.FOCUS)
                    stateStore.setFocusDurationMinutes(25, persistNow = true)
                    stateStore.startOrResumeTimer()
                    stateStore.setFullscreen(true)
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
                    val t = stateStore.uiState.value.timer
                    adManager.maybeShowBreakInterstitial(
                        isTimerRunning = t.isRunning,
                        isFullscreen = t.isFullscreen
                    )
                },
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

    private fun handleGoogleSignIn() {
        lifecycleScope.launch {
            val result = syncManager.signInWithGoogle(this@MainActivity)
            if (result.isSuccess) {
                val pulled = syncManager.pullState().getOrNull()
                if (pulled != null && !pulled.stateJson.isNullOrBlank()) {
                    stateStore.applyRemoteCloudState(pulled.stateJson, pulled.proUnlocked)
                }
                syncManager.pushState(
                    rawStateJson = stateStore.exportRawStateJson(),
                    proUnlocked = stateStore.uiState.value.personalization.proUnlocked,
                    silent = false
                )
            }
        }
    }

    private fun handleEmailSignIn(email: String, password: String) {
        lifecycleScope.launch {
            val result = syncManager.signInWithEmail(email, password)
            if (result.isSuccess) {
                val pulled = syncManager.pullState().getOrNull()
                if (pulled != null && !pulled.stateJson.isNullOrBlank()) {
                    stateStore.applyRemoteCloudState(pulled.stateJson, pulled.proUnlocked)
                }
                syncManager.pushState(
                    rawStateJson = stateStore.exportRawStateJson(),
                    proUnlocked = stateStore.uiState.value.personalization.proUnlocked,
                    silent = false
                )
            }
        }
    }

    private fun handleEmailSignUp(name: String, email: String, password: String) {
        lifecycleScope.launch {
            val result = syncManager.createAccountWithEmail(name, email, password)
            if (result.isSuccess) {
                syncManager.pushState(
                    rawStateJson = stateStore.exportRawStateJson(),
                    proUnlocked = stateStore.uiState.value.personalization.proUnlocked,
                    silent = false
                )
            }
        }
    }

    private fun handleEmailForgotPassword(email: String) {
        lifecycleScope.launch {
            syncManager.sendPasswordReset(email)
        }
    }

    private fun handleManualSyncNow() {
        lifecycleScope.launch {
            val prevSyncedMs = syncManager.getLastSyncedAtMs()
            val pulled = syncManager.pullState().getOrNull()
            if (pulled != null) {
                val shouldApplyRemote = !pulled.stateJson.isNullOrBlank() &&
                    (prevSyncedMs <= 0L || pulled.updatedAtMs > prevSyncedMs)
                if (shouldApplyRemote) {
                    stateStore.applyRemoteCloudState(pulled.stateJson, pulled.proUnlocked)
                } else if (pulled.proUnlocked && !stateStore.uiState.value.personalization.proUnlocked) {
                    stateStore.applyRemoteCloudState(null, true)
                }
            }
            syncManager.pushState(
                rawStateJson = stateStore.exportRawStateJson(),
                proUnlocked = stateStore.uiState.value.personalization.proUnlocked,
                silent = false
            )
        }
    }

    private fun handleCheckForUpdates() {
        val strings = appStringsFor(stateStore.uiState.value.personalization.languageCode)
        updateNotice = strings.updateChecking
        lifecycleScope.launch {
            updateChecker.checkPlayInAppUpdate(
                activity = this@MainActivity,
                launcher = updateFlowLauncher,
                onDownloaded = { updateChecker.completeDownloadedPlayUpdate() }
            )
            when (val result = updateChecker.checkRemoteManifest(BuildConfig.VERSION_NAME)) {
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
        }
    }

    private fun handleWatchXpAd() {
        val state = stateStore.uiState.value
        val strings = appStringsFor(state.personalization.languageCode)
        if (state.xpAdsWatchedToday >= AdManager.MAX_XP_ADS_PER_DAY) {
            adNotice = strings.adDailyCapReached
            return
        }
        adManager.showRewardedAd(
            onEarned = {
                val gained = stateStore.grantRewardedAdXp(AdManager.REWARD_XP_AMOUNT)
                if (gained > 0) {
                    adNotice = String.format(strings.adXpEarnedFmt, gained)
                }
            },
            onNotReady = { adNotice = strings.adNotReadyToast },
            onNotCompleted = { adNotice = strings.adNotCompletedToast }
        )
    }

    private fun handleWatchFreezeAd() {
        val state = stateStore.uiState.value
        val strings = appStringsFor(state.personalization.languageCode)
        if (state.freezeAdWatchedToday) {
            adNotice = strings.adDailyCapReached
            return
        }
        adManager.showRewardedAd(
            onEarned = {
                if (stateStore.grantRewardedStreakFreeze()) {
                    adNotice = strings.adFreezeEarned
                }
            },
            onNotReady = { adNotice = strings.adNotReadyToast },
            onNotCompleted = { adNotice = strings.adNotCompletedToast }
        )
    }

    private fun handleWatchDoubleXpAd() {
        val state = stateStore.uiState.value
        val strings = appStringsFor(state.personalization.languageCode)
        val summary = state.lastCompletedSession ?: return
        if (!summary.counted || summary.doubledXp || summary.xpEarned <= 0) return
        adManager.showDoubleSessionXpAd(
            onEarned = {
                val bonus = stateStore.doubleCompletedSessionXp()
                if (bonus > 0) {
                    adNotice = String.format(strings.adDoubleXpEarnedFmt, bonus)
                }
            },
            onNotReady = { adNotice = strings.adNotReadyToast },
            onNotCompleted = { adNotice = strings.adNotCompletedToast }
        )
    }

    private fun handleSignOut() {
        autoSyncJob?.cancel()
        lifecycleScope.launch {
            syncManager.signOut()
        }
    }

    private fun handleDeleteAccount() {
        autoSyncJob?.cancel()
        lifecycleScope.launch {
            val result = syncManager.deleteAccount()
            if (result.isSuccess) {
                stateStore.resetForDeletedAccount()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (::stateStore.isInitialized) {
            stateStore.refreshReminderCount()
            stateStore.syncNotificationPermission(NotificationHelper.hasNotificationPermission(this))
            if (::syncManager.isInitialized) {
                syncManager.refreshSessionState()
            }
            if (::updateChecker.isInitialized) {
                updateChecker.resumeIfDownloaded {
                    updateChecker.completeDownloadedPlayUpdate()
                }
            }
            if (stateStore.uiState.value.timer.isRunning) {
                val completed = stateStore.tickTimer()
                val t = stateStore.uiState.value.timer
                if (completed && !t.soundMuted && ::audioEngine.isInitialized) {
                    audioEngine.playChime(t.chimeTone)
                }
            }
        }
    }

    override fun onDestroy() {
        if (::updateChecker.isInitialized) {
            updateChecker.release()
        }
        if (::audioEngine.isInitialized) {
            audioEngine.release()
        }
        if (::adManager.isInitialized) {
            adManager.onDestroy()
        }
        super.onDestroy()
    }
}
