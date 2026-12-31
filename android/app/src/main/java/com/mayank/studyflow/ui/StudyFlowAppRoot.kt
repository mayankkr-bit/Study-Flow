package com.mayank.studyflow.ui

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.PowerManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.mayank.studyflow.AdManager
import com.mayank.studyflow.AvailableUpdate
import com.mayank.studyflow.data.AmbientSound
import com.mayank.studyflow.data.ChimeTone
import com.mayank.studyflow.data.SubTaskItem
import com.mayank.studyflow.data.ClockFont
import com.mayank.studyflow.data.ClockStyle
import com.mayank.studyflow.data.EnergyLevel
import com.mayank.studyflow.data.FocusTaskOption
import com.mayank.studyflow.data.RemoteAnnouncement
import com.mayank.studyflow.data.StudyBlock
import com.mayank.studyflow.data.StudyFlowUiState
import com.mayank.studyflow.data.StudyTab
import com.mayank.studyflow.data.SubjectDifficulty
import com.mayank.studyflow.data.TaskPriority
import com.mayank.studyflow.data.TimerMode
import com.mayank.studyflow.ui.components.CompeteRoomsSheet
import com.mayank.studyflow.ui.components.FloatingBottomDock
import com.mayank.studyflow.ui.components.FullscreenFocusOverlay
import com.mayank.studyflow.ui.components.LanguagePickerScreen
import com.mayank.studyflow.ui.components.OnboardingGuideOverlay
import com.mayank.studyflow.ui.components.SessionCompleteOverlay
import com.mayank.studyflow.ui.components.SharedTopHeader
import com.mayank.studyflow.ui.components.SplashScreen
import com.mayank.studyflow.ui.components.TimeOfDayAmbientGlow
import com.mayank.studyflow.ui.components.BuddyRobotAvatar
import com.mayank.studyflow.ui.components.StudyBuddyChatBubble
import com.mayank.studyflow.ui.components.StudyBuddyOverlay
import com.mayank.studyflow.ui.components.StudyBuddyTourOverlay
import com.mayank.studyflow.ui.components.WelcomeBackOverlay
import com.mayank.studyflow.ui.screens.BadgesShowcaseModalSheet
import com.mayank.studyflow.ui.screens.BlockerScreen
import com.mayank.studyflow.ui.screens.CalendarScreen
import com.mayank.studyflow.ui.screens.InsightsScreen
import com.mayank.studyflow.ui.screens.MoreScreen
import com.mayank.studyflow.ui.screens.PermissionsSetupScreen
import com.mayank.studyflow.ui.screens.PlanScreen
import com.mayank.studyflow.ui.screens.ProfileSetupScreen
import com.mayank.studyflow.ui.screens.TasksScreen
import com.mayank.studyflow.ui.screens.TimerScreen
import com.mayank.studyflow.ui.theme.AuroraBackdrop
import com.mayank.studyflow.ui.theme.CompleteLookPreset
import com.mayank.studyflow.ui.theme.DeskMicroParticlesOverlay
import com.mayank.studyflow.ui.theme.DynamicSkyTintOverlay
import com.mayank.studyflow.ui.theme.GlassCard
import com.mayank.studyflow.ui.theme.GradientPillButton
import com.mayank.studyflow.ui.theme.InteractiveWindowFogOverlay
import com.mayank.studyflow.ui.theme.LiquidModalBackdrop
import com.mayank.studyflow.ui.theme.LocalAnimationsActive
import com.mayank.studyflow.ui.theme.LocalAppStrings
import com.mayank.studyflow.ui.theme.LocalHapticsHelper
import com.mayank.studyflow.ui.theme.PersonalizationCatalog
import com.mayank.studyflow.ui.theme.StudyFlowTheme
import com.mayank.studyflow.ui.theme.appStringsFor
import com.mayank.studyflow.ui.theme.liquidGlassSurface
import com.mayank.studyflow.ui.insights.DailyMomentumCardGenerator
import com.mayank.studyflow.ui.insights.PosterThemeColors
import com.mayank.studyflow.ui.theme.rememberHapticsHelper
import com.mayank.studyflow.ui.components.LimitedEditionPlate
import com.mayank.studyflow.ui.components.OfferCountdownText
import com.mayank.studyflow.ui.components.SpecialThemeDetailDialog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar
import kotlin.math.roundToInt

/**
 * Root Compose shell for StudyFlow (100% pure Kotlin + Jetpack Compose, NO WebView).
 *
 * Vertical layout contract:
 *  - Top `Modifier.weight(1f)`: Aurora backdrop, SharedTopHeader, AnimatedContent 6 tabs
 *    (220ms fade + subtle 24dp slide), FloatingBottomDock, StudyBuddyOverlay.
 *  - Bottom `Modifier.fillMaxWidth().navigationBarsPadding()`: Native AdMob Adaptive Banner
 *    placed strictly BELOW the dock so it NEVER overlaps any button or navigation item.
 *  - FullscreenFocusOverlay, SessionCompleteOverlay & SplashScreen cleanly layer at root level.
 */
@Composable
fun StudyFlowAppRoot(
    state: StudyFlowUiState,
    showSplash: Boolean,
    isAuthReady: Boolean = true,
    isPersistedSignedIn: Boolean = false,
    canDismissSplash: Boolean = true,
    onSplashFinished: () -> Unit,
    onSelectTab: (StudyTab) -> Unit,
    onToggleAlerts: () -> Unit,
    onToggleTheme: () -> Unit,
    onToggleBuddyCollapsed: () -> Unit,
    onSetBuddyBubbleOpen: (Boolean) -> Unit,
    onBuddyOffsetChange: (Float, Boolean) -> Unit,
    onSelectTimerMode: (TimerMode) -> Unit,
    onDialDurationChange: (Int, Boolean) -> Unit,
    onSetFocusPreset: (Int) -> Unit,
    onSetBreakDuration: (Int) -> Unit,
    onStartOrResumeTimer: () -> Unit,
    onPauseTimer: () -> Unit,
    onResetTimer: () -> Unit,
    onFinishCountUp: () -> Unit,
    onEndAndSaveSession: () -> Unit = onFinishCountUp,
    onSetFullscreen: (Boolean) -> Unit,
    onSelectSubject: (String?) -> Unit,
    onAddSubject: (String, Long) -> Unit,
    onDeleteSubject: (String) -> Unit,
    onSelectTask: (FocusTaskOption?) -> Unit,
    onAddQuickTask: (String, Int, String?) -> Unit,
    onSelectClockStyle: (ClockStyle) -> Unit,
    onSelectClockFont: (ClockFont) -> Unit,
    onSelectAmbientSound: (AmbientSound) -> Unit,
    onAmbientVolumeChange: (Float, Boolean) -> Unit,
    onSelectChimeTone: (ChimeTone) -> Unit,
    onPreviewChime: (ChimeTone) -> Unit,
    onToggleAutoPomodoro: (Boolean) -> Unit,
    onToggleContinuousMode: (Boolean) -> Unit = {},
    onToggleAutoFullscreen: (Boolean) -> Unit,
    onExtendSession: (Int) -> Int = { 0 },
    onSkipBreak: () -> Unit = {},
    onToggleSoundMuted: () -> Unit,
    onStartBreakAfterComplete: () -> Unit,
    onDismissSessionComplete: () -> Unit,
    onApplyStreakFreeze: () -> Boolean,
    onUpdateGoalTitle: (String) -> Unit,
    onLogQuickMinutes: (Int) -> Unit,
    onSaveTask: (String?, String, String?, TaskPriority, Int, String?) -> Unit,
    onSaveTaskFull: ((String?, String, String?, TaskPriority, Int, String?, Int, Boolean, List<SubTaskItem>, String) -> Unit)? = null,
    onToggleTaskCompleted: (String) -> Int,
    onDeleteTask: (String) -> Unit,
    onRestoreTask: (FocusTaskOption) -> Unit = {},
    onFocusTask: (FocusTaskOption) -> Unit,
    onSetPlannerDailyHours: (Float, Boolean) -> Unit,
    onTogglePlannerRestDay: (Int) -> Unit,
    onSavePlannerTarget: (String?, String, Long, String, SubjectDifficulty, Float, Float) -> Unit,
    onDeletePlannerTarget: (String) -> Unit,
    onStartStudyBlock: (StudyBlock) -> Unit,
    onConvertBlockToTask: (StudyBlock) -> Unit,
    onApplySmartSchedule: (Float, List<StudyBlock>) -> Unit = { _, _ -> },
    onSaveExam: (String?, String, Long, String, String, Boolean, Float) -> Unit,
    onUpdateDailyReminder: (Boolean, Int, Int) -> Unit,
    onApplyLook: (CompleteLookPreset) -> Unit,
    onSelectPalette: (String) -> Unit,
    onSelectAccent: (String) -> Unit,
    onSelectWallpaper: (String) -> Unit,
    onClaimQuestXp: (String, Int) -> Int,
    onClaimBadgeXp: (String, Int) -> Int,
    onBuyOrEquipSkin: (String, Int) -> String,
    onSelectBuddyDesign: (String) -> Unit = {},
    onPurchaseStreakFreeze: () -> Boolean,
    onSelectLanguage: (String) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onUnlockCustomization: (String, String, Int) -> String,
    onUnlockAllLooks: () -> Unit,
    onGoogleSignIn: () -> Unit,
    onEmailSignIn: (String, String) -> Unit = { _, _ -> },
    onEmailSignUp: (String, String, String) -> Unit = { _, _, _ -> },
    onEmailForgotPassword: (String) -> Unit = {},
    onSignOut: () -> Unit,
    onDeleteAccount: (String?) -> Unit = {},
    hasUnsyncedChanges: Boolean = false,
    requiresPasswordReauth: Boolean = false,
    onCompleteOnboardingSetup: (Int, List<String>) -> Unit = { _, _ -> },
    onMarkOnboardingSeen: () -> Unit,
    onMarkTourCompleted: () -> Unit = {},
    onStart25mSprint: () -> Unit = {},
    onUiClick: () -> Unit = {},
    onResetAllData: () -> Unit,
    availableUpdate: AvailableUpdate? = null,
    onDismissUpdate: () -> Unit = {},
    onCheckForUpdates: () -> Unit = {},
    updateNotice: String? = null,
    onClearUpdateNotice: () -> Unit = {},
    adNotice: String? = null,
    onClearAdNotice: () -> Unit = {},
    onWatchXpAd: () -> Unit = {},
    onWatchFreezeAd: () -> Unit = {},
    onWatchDoubleXpAd: () -> Unit = {},
    onReportSaved: () -> Unit = {},
    onSelectEnergyLevel: (EnergyLevel) -> Unit = {},
    onSelectReflection: (String?, EnergyLevel) -> Unit = { _, _ -> },
    onToggleStrictMode: (Boolean) -> Unit = {},
    onExitStrictEarly: () -> Unit = onResetTimer,
    onToggleExamWeekMode: (Boolean) -> Unit = {},
    onPinExam: (String?) -> Unit = {},
    onRateFocusQuality: (String?, Int) -> Unit = { _, _ -> },
    onTakeSmartBreak5m: () -> Unit = {},
    onPreviewAmbient3s: (AmbientSound, () -> Unit) -> Unit = { _, _ -> },
    onPreviewChime3s: (ChimeTone, () -> Unit) -> Unit = { _, _ -> },
    onStopAudioPreview: () -> Unit = {},
    onScheduleRevision: (String) -> Boolean = { false },
    onWelcomeBackResume: () -> Unit = {},
    onWelcomeBackRestart: () -> Unit = {},
    onDismissIncomingNudge: () -> Unit = {},
    onDismissNewYearBanner: () -> Unit = {},
    onEquipNewYearBundle: () -> Unit = {},
    onRefreshLeaderboard: () -> Unit = {},
    onClaimUsername: (String, String, (String?) -> Unit) -> Unit = { _, _, cb -> cb(null) },
    onCreateRoom: (String, (String?) -> Unit) -> Unit = { _, cb -> cb(null) },
    onCreateRoomConfig: (com.mayank.studyflow.data.RoomCreateConfig, (String?) -> Unit) -> Unit = { cfg, cb -> onCreateRoom(cfg.name, cb) },
    onJoinRoom: (String, (String?) -> Unit) -> Unit = { _, cb -> cb(null) },
    onRefreshRoom: () -> Unit = {},
    onLeaveRoom: () -> Unit = {},
    onNudgeMember: (String, (String?) -> Unit) -> Unit = { _, cb -> cb(null) },
    publicRoomCounts: Map<String, Pair<Int, Int>> = emptyMap(),
    publicRoomDirectory: List<com.mayank.studyflow.data.PublicRoomDirectoryItem> = emptyList(),
    onRefreshPublicRooms: () -> Unit = {},
    onJoinPublicRoom: (com.mayank.studyflow.data.CuratedFocusRoomSpec, (String?) -> Unit) -> Unit = { _, cb -> cb(null) },
    onUpdateRoomAdmin: (String, com.mayank.studyflow.data.RoomAdminUpdate, (String?) -> Unit) -> Unit = { _, _, cb -> cb(null) },
    onRemoveRoomMember: (String, String, (String?) -> Unit) -> Unit = { _, _, cb -> cb(null) },
    onSendRoomReaction: (String, com.mayank.studyflow.data.RoomReactionType, (String?) -> Unit) -> Unit = { _, _, cb -> cb(null) },
    onUnlockPromoBadge: (String) -> Unit = {},
    onCheckUsernameAvailability: suspend (String) -> Result<Boolean> = { Result.success(true) },
    onCompleteUserProfile: (String, String, String, String, Int, (String?) -> Unit) -> Unit = { _, _, _, _, _, cb -> cb(null) },
    onUpdateProfileDetails: (String, String, String) -> Unit = { _, _, _ -> },
    onClearCloudStatusMessage: () -> Unit = {},
    onMarkPermissionsSetupSeen: () -> Unit = {},
    onToggleFloatingBuddy: (Boolean) -> Unit = {},
    onToggleFocusBlocker: (Boolean) -> Unit = {},
    onConfirmLanguageSelection: (String) -> Unit = onSelectLanguage,
    onTogglePinTop3Task: (String) -> Boolean = { false },
    onSetAnchorTask: (String?, String?, Boolean) -> Unit = { _, _, _ -> },
    onToggleAnchorTaskCompleted: () -> Unit = {},
    onToggleDynamicSkyTint: (Boolean) -> Unit = {},
    onToggleAmbientParticles: (Boolean) -> Unit = {},
    onDismissStreakShieldNotice: () -> Unit = {},
    onDismissRecoveryNotice: () -> Unit = {},
    quickAddFocusTrigger: Int = 0,
    remoteAnnouncement: RemoteAnnouncement? = null,
    onDismissRemoteAnnouncement: (String) -> Unit = {},
    pendingActionRoute: String? = null,
    onConsumePendingActionRoute: () -> Unit = {},
    bannerContent: @Composable () -> Unit
) {
    val appStrings = remember(state.personalization.languageCode) {
        appStringsFor(state.personalization.languageCode)
    }
    val isRtl = state.personalization.languageCode == "ar"
    val clickSoundCallback = remember(state.timer.soundMuted, onUiClick) {
        if (state.timer.soundMuted) null else onUiClick
    }
    val hapticsHelper = rememberHapticsHelper(
        enabled = state.personalization.hapticsEnabled,
        onClickSound = clickSoundCallback
    )
    val rootContext = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val powerManager = remember(rootContext) {
        rootContext.getSystemService(Context.POWER_SERVICE) as? PowerManager
    }
    var isLifecycleStarted by remember(lifecycleOwner) {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))
    }
    var isPowerSaveMode by remember(powerManager) {
        mutableStateOf(powerManager?.isPowerSaveMode == true)
    }
    DisposableEffect(lifecycleOwner, rootContext, powerManager) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> {
                    isLifecycleStarted = true
                    isPowerSaveMode = powerManager?.isPowerSaveMode == true
                }
                Lifecycle.Event.ON_RESUME -> {
                    isPowerSaveMode = powerManager?.isPowerSaveMode == true
                }
                Lifecycle.Event.ON_STOP -> {
                    isLifecycleStarted = false
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        val powerSaveReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                if (intent?.action == PowerManager.ACTION_POWER_SAVE_MODE_CHANGED) {
                    isPowerSaveMode = powerManager?.isPowerSaveMode == true
                }
            }
        }
        val registered = runCatching {
            ContextCompat.registerReceiver(
                rootContext,
                powerSaveReceiver,
                IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED),
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
            true
        }.getOrDefault(false)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            if (registered) {
                runCatching { rootContext.unregisterReceiver(powerSaveReceiver) }
            }
        }
    }
    val animationsActive = isLifecycleStarted && !isPowerSaveMode
    LaunchedEffect(state.activeTab) {
        if (state.activeTab != StudyTab.MORE) {
            onStopAudioPreview()
        }
    }
    CompositionLocalProvider(
        LocalAppStrings provides appStrings,
        LocalHapticsHelper provides hapticsHelper,
        LocalAnimationsActive provides animationsActive,
        LocalLayoutDirection provides if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    ) {
    StudyFlowTheme(
        isDarkTheme = state.isDarkTheme,
        paletteId = state.personalization.paletteId,
        accentId = state.personalization.accentId
    ) {
        val colors = StudyFlowTheme.colors
        val strings = LocalAppStrings.current
        val context = LocalContext.current
        val rootScope = rememberCoroutineScope()
        val density = LocalDensity.current
        val tabSlidePx = remember(density) { with(density) { 24.dp.roundToPx() } }

        var shopOpen by remember { mutableStateOf(false) }
        var guideOpen by remember { mutableStateOf(false) }
        var replayTourOpen by remember { mutableStateOf(false) }
        var toastMessage by remember { mutableStateOf<String?>(null) }
        var pendingAuthOnboarding by remember { mutableStateOf(false) }
        var pendingAuthHours by remember { mutableStateOf(2) }
        var pendingAuthTags by remember { mutableStateOf<List<String>>(emptyList()) }
        var competeSheetOpen by remember { mutableStateOf(false) }
        var competeInitialTab by remember { mutableStateOf(0) }
        var permissionsHubOpen by remember { mutableStateOf(false) }
        var blockerOpen by remember { mutableStateOf(false) }
        var badgesSheetOpen by remember { mutableStateOf(false) }
        var xpRulesDialogOpen by remember { mutableStateOf(false) }
        var nyBundleDialogOpen by remember { mutableStateOf(false) }
        var nyBundleNotice by remember { mutableStateOf<String?>(null) }
        var requestedMoreSection by remember { mutableStateOf<String?>(null) }
        var tasksSubTab by remember { mutableStateOf(0) } // 0 = Tasks, 1 = Plan, 2 = Calendar
        LaunchedEffect(state.activeTab) {
            when (state.activeTab) {
                StudyTab.PLAN -> {
                    tasksSubTab = 1
                    onSelectTab(StudyTab.TASKS)
                }
                StudyTab.CALENDAR -> {
                    tasksSubTab = 2
                    onSelectTab(StudyTab.TASKS)
                }
                else -> Unit
            }
        }
        val handleActionRoute: (String?) -> Unit = { rawRoute ->
            when (rawRoute?.trim()?.lowercase()) {
                "shop", "quests", "store" -> {
                    requestedMoreSection = "shop"
                    onSelectTab(StudyTab.MORE)
                }
                "themes", "appearance", "look", "looks" -> {
                    requestedMoreSection = "themes"
                    onSelectTab(StudyTab.MORE)
                }
                "clocks", "clock" -> {
                    requestedMoreSection = "clocks"
                    onSelectTab(StudyTab.MORE)
                }
                "sound", "audio", "chime" -> {
                    requestedMoreSection = "sound"
                    onSelectTab(StudyTab.MORE)
                }
                "settings", "language" -> {
                    requestedMoreSection = "settings"
                    onSelectTab(StudyTab.MORE)
                }
                "account", "sync", "profile" -> {
                    requestedMoreSection = "account"
                    onSelectTab(StudyTab.MORE)
                }
                "more" -> onSelectTab(StudyTab.MORE)
                "timer", "focus" -> onSelectTab(StudyTab.TIMER)
                "tasks", "task" -> {
                    tasksSubTab = 0
                    onSelectTab(StudyTab.TASKS)
                }
                "plan", "planner" -> {
                    tasksSubTab = 1
                    onSelectTab(StudyTab.TASKS)
                }
                "insights", "stats" -> onSelectTab(StudyTab.INSIGHTS)
                "calendar", "exams" -> {
                    tasksSubTab = 2
                    onSelectTab(StudyTab.TASKS)
                }
                "blocker", "block" -> onSelectTab(StudyTab.BLOCKER)
                else -> Unit
            }
        }
        LaunchedEffect(pendingActionRoute) {
            if (!pendingActionRoute.isNullOrBlank()) {
                handleActionRoute(pendingActionRoute)
                onConsumePendingActionRoute()
            }
        }
        val remoteBannerVisible = remoteAnnouncement != null && !state.timer.isFullscreen
        var nyBannerExpired by remember { mutableStateOf(false) }
        val nyBannerVisible = PersonalizationCatalog.isNewYearBannerActive(state.personalization) &&
            !nyBannerExpired &&
            !state.timer.isFullscreen
        val upcomingExamAlert = remember(state.planner.targets, state.todayMinutes, state.insights.thisWeekReport.dateRangeLabel) {
            findNearestUpcomingExamAlert(state.planner.targets)
        }

        val activeSubject = remember(state.subjects, state.timer.selectedSubjectId) {
            state.subjects.firstOrNull { it.id == state.timer.selectedSubjectId }
        }
        val activeSubjectColor = activeSubject?.let { Color(it.colorHex) }
        val showLanguagePicker = !showSplash &&
            isAuthReady &&
            !state.personalization.hasSelectedLanguage &&
            !state.timer.isRunning &&
            !state.timer.isFullscreen
        val isEffectivelySignedIn = state.cloudAccount.isSignedIn || isPersistedSignedIn
        val showProfileSetup = !showSplash &&
            isAuthReady &&
            !showLanguagePicker &&
            state.cloudAccount.isSignedIn &&
            !state.personalization.profileCompleted &&
            !state.timer.isRunning &&
            !state.timer.isFullscreen
        val needsSignIn = isAuthReady &&
            !isEffectivelySignedIn &&
            state.personalization.guestId.isBlank()
        val showGuide = !state.timer.isRunning &&
            !state.timer.isFullscreen &&
            !showLanguagePicker &&
            !showProfileSetup &&
            (guideOpen || (!showSplash && isAuthReady && (needsSignIn || (!isEffectivelySignedIn && !state.personalization.hasSeenOnboarding))))
        val showTour = !state.timer.isRunning &&
            !state.timer.isFullscreen &&
            !showLanguagePicker &&
            !showProfileSetup &&
            replayTourOpen
        val showPermissionsSetup = !state.timer.isRunning &&
            !state.timer.isFullscreen &&
            !showSplash &&
            isAuthReady &&
            !showProfileSetup &&
            !showGuide &&
            !showTour &&
            (permissionsHubOpen || (
                state.personalization.hasSeenOnboarding &&
                    state.personalization.tourCompleted &&
                    !state.personalization.permissionsSetupSeen
                ))

        var lastSeenLevel by remember { mutableStateOf(state.rankInfo.level) }
        LaunchedEffect(state.rankInfo.level) {
            val currentLvl = state.rankInfo.level
            if (currentLvl > lastSeenLevel && !showSplash) {
                hapticsHelper.reward()
                toastMessage = "Level Up! ${strings.headerLevelShort} $currentLvl · ${state.rankInfo.rankName}"
            }
            lastSeenLevel = currentLvl
        }

        LaunchedEffect(toastMessage) {
            if (toastMessage != null) {
                delay(2_600L)
                toastMessage = null
            }
        }

        LaunchedEffect(state.cloudAccount.statusMessage) {
            val msg = state.cloudAccount.statusMessage
            if (!msg.isNullOrBlank()) {
                toastMessage = msg
                onClearCloudStatusMessage()
            }
        }

        LaunchedEffect(isAuthReady, isEffectivelySignedIn, pendingAuthOnboarding) {
            if (isAuthReady && isEffectivelySignedIn) {
                if (pendingAuthOnboarding || guideOpen) {
                    pendingAuthOnboarding = false
                    guideOpen = false
                }
                if (!state.personalization.hasSeenOnboarding) {
                    // Repair missing onboarding flag for already signed-in users without touching daily goal or data.
                    onMarkOnboardingSeen()
                }
            }
        }

        LaunchedEffect(updateNotice) {
            if (!updateNotice.isNullOrBlank()) {
                toastMessage = updateNotice
                onClearUpdateNotice()
            }
        }

        LaunchedEffect(adNotice) {
            if (!adNotice.isNullOrBlank()) {
                toastMessage = adNotice
                onClearAdNotice()
            }
        }

        // Back-button priority: Splash -> Guide -> Tour -> Update -> Fullscreen -> SessionComplete -> Shop -> Coach Hub -> Non-Timer tab -> Exit
        BackHandler(
            enabled = showSplash ||
                showGuide ||
                showTour ||
                showPermissionsSetup ||
                blockerOpen ||
                badgesSheetOpen ||
                availableUpdate != null ||
                competeSheetOpen ||
                (state.timer.isFullscreen && !state.timer.isRunning) ||
                state.lastCompletedSession != null ||
                shopOpen ||
                state.buddyBubbleOpen ||
                state.activeTab != StudyTab.TIMER
        ) {
            when {
                showSplash -> if (canDismissSplash) onSplashFinished()
                showGuide -> {
                    if (guideOpen || !needsSignIn) {
                        guideOpen = false
                        onMarkOnboardingSeen()
                    }
                }
                showTour -> {
                    replayTourOpen = false
                    onMarkTourCompleted()
                }
                showPermissionsSetup -> {
                    permissionsHubOpen = false
                    onMarkPermissionsSetupSeen()
                }
                blockerOpen -> blockerOpen = false
                badgesSheetOpen -> badgesSheetOpen = false
                availableUpdate != null -> onDismissUpdate()
                competeSheetOpen -> competeSheetOpen = false
                state.timer.isFullscreen -> onSetFullscreen(false)
                state.lastCompletedSession != null -> onDismissSessionComplete()
                shopOpen -> shopOpen = false
                state.buddyBubbleOpen -> onSetBuddyBubbleOpen(false)
                state.activeTab != StudyTab.TIMER -> onSelectTab(StudyTab.TIMER)
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.bgPrimary)
        ) {
            // Strict vertical Column separating main UI/dock from bottom AdMob Adaptive Banner
            Column(modifier = Modifier.fillMaxSize()) {
                // Upper weighted area containing backdrop, header, active tab, floating dock, and Study Buddy
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    AuroraBackdrop(
                        modifier = Modifier.fillMaxSize(),
                        wallpaperId = state.personalization.wallpaperId,
                        animated = !state.timer.isFullscreen
                    )

                    if (!state.timer.isFullscreen) {
                        DynamicSkyTintOverlay(
                            enabled = state.personalization.dynamicSkyTintEnabled,
                            modifier = Modifier.fillMaxSize()
                        )
                        DeskMicroParticlesOverlay(
                            enabled = state.personalization.ambientParticlesEnabled,
                            wallpaperId = state.personalization.wallpaperId,
                            modifier = Modifier.fillMaxSize()
                        )
                        InteractiveWindowFogOverlay(
                            enabled = PersonalizationCatalog.isAmbientWindowTheme(state.personalization.wallpaperId),
                            isPaused = state.timer.isPaused,
                            modifier = Modifier.fillMaxSize()
                        )
                        TimeOfDayAmbientGlow(
                            modifier = Modifier.align(Alignment.TopCenter),
                            height = 220.dp
                        )
                    }

                    Column(modifier = Modifier.fillMaxSize()) {
                        val headerUnlockedBadgesCount = remember(
                            state.sessionsToday,
                            state.streakDays,
                            state.insights.totalMinutesAllTime,
                            state.tasks,
                            state.personalization.claimedBadgeIds,
                            state.personalization.unlockedPromoBadges,
                            state.personalization.username
                        ) {
                            PersonalizationCatalog.BADGES.count {
                                PersonalizationCatalog.isBadgeUnlocked(it.id, state)
                            }
                        }
                        SharedTopHeader(
                            state = state,
                            onToggleTheme = onToggleTheme,
                            onOpenSettings = { onSelectTab(StudyTab.MORE) },
                            onOpenShop = { shopOpen = true },
                            onOpenCompete = {
                                competeInitialTab = 0
                                competeSheetOpen = true
                            },
                            onOpenBadges = { badgesSheetOpen = true },
                            onOpenXpRules = { xpRulesDialogOpen = true },
                            unlockedBadgesCount = headerUnlockedBadgesCount
                        )

                        // Friendly Duolingo-style Streak Shield confirmation banner
                        val shieldNotice = state.streakShieldNotice
                        androidx.compose.animation.AnimatedVisibility(
                            visible = shieldNotice != null && !state.timer.isFullscreen,
                            enter = fadeIn(tween(220)) + slideInVertically(initialOffsetY = { -it / 2 }),
                            exit = fadeOut(tween(180)) + slideOutVertically(targetOffsetY = { -it / 2 })
                        ) {
                            if (shieldNotice != null) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = Color(0xFF38BDF8).copy(alpha = if (colors.isDark) 0.18f else 0.14f),
                                    border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.50f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 4.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable { onDismissStreakShieldNotice() }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Shield,
                                            contentDescription = null,
                                            tint = if (colors.isDark) Color(0xFF7DD3FC) else Color(0xFF0284C7),
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = shieldNotice,
                                            color = colors.textPrimary,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 2,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = strings.commonClose,
                                            tint = colors.textSecondary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Friendly Focus Recovery / Comeback confirmation banner
                        val recoveryNotice = state.recoveryNotice
                        androidx.compose.animation.AnimatedVisibility(
                            visible = recoveryNotice != null && !state.timer.isFullscreen,
                            enter = fadeIn(tween(220)) + slideInVertically(initialOffsetY = { -it / 2 }),
                            exit = fadeOut(tween(180)) + slideOutVertically(targetOffsetY = { -it / 2 })
                        ) {
                            if (recoveryNotice != null) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = colors.success.copy(alpha = if (colors.isDark) 0.16f else 0.12f),
                                    border = BorderStroke(1.dp, colors.success.copy(alpha = 0.45f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 4.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable { onDismissRecoveryNotice() }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = colors.success,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = recoveryNotice,
                                            color = colors.textPrimary,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 2,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = strings.commonClose,
                                            tint = colors.textSecondary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Friendly incoming friend Nudge banner from Study Circle
                        val incomingNudge = state.incomingNudge
                        androidx.compose.animation.AnimatedVisibility(
                            visible = incomingNudge != null && !state.timer.isFullscreen
                        ) {
                            if (incomingNudge != null) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = colors.accentStart.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, colors.accentStart.copy(alpha = 0.42f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 4.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable { onDismissIncomingNudge() }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = incomingNudge.message,
                                            color = colors.textPrimary,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 2,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = strings.commonClose,
                                            tint = colors.textSecondary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Live remote announcement banner (Firestore: app_config/announcement)
                        androidx.compose.animation.AnimatedVisibility(visible = remoteBannerVisible) {
                            remoteAnnouncement?.let { ann ->
                                val hasCta = !ann.ctaText.isNullOrBlank()
                                val hasRoute = !ann.actionRoute.isNullOrBlank()
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (colors.isLight) Color(0xFFFFFFFF).copy(alpha = 0.94f) else colors.cardSurface.copy(alpha = 0.94f),
                                    border = BorderStroke(1.dp, colors.accentStart.copy(alpha = 0.55f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 4.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .then(
                                            if (hasRoute) {
                                                Modifier.clickable {
                                                    hapticsHelper.tap()
                                                    handleActionRoute(ann.actionRoute)
                                                }
                                            } else {
                                                Modifier
                                            }
                                        )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(RoundedCornerShape(9.dp))
                                                .background(colors.accentStart.copy(alpha = 0.16f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Campaign,
                                                contentDescription = null,
                                                tint = colors.accentStart,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(1.dp)
                                        ) {
                                            if (ann.title.isNotBlank()) {
                                                Text(
                                                    text = ann.title,
                                                    color = colors.textPrimary,
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    lineHeight = 14.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            if (ann.message.isNotBlank()) {
                                                Text(
                                                    text = ann.message,
                                                    color = colors.textSecondary,
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    lineHeight = 13.5.sp,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        if (hasCta) {
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = colors.accentStart,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .clickable {
                                                        hapticsHelper.tap()
                                                        handleActionRoute(ann.actionRoute)
                                                    }
                                            ) {
                                                Text(
                                                    text = ann.ctaText.orEmpty(),
                                                    color = Color.White,
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                                )
                                            }
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(26.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable {
                                                    hapticsHelper.tap()
                                                    onDismissRemoteAnnouncement(ann.id)
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = strings.commonClose,
                                                tint = colors.textSecondary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Limited Edition Midnight Frost 2027 promo banner (dismissible, auto-hides after 10 Jan 2027)
                        androidx.compose.animation.AnimatedVisibility(
                            visible = nyBannerVisible,
                            enter = fadeIn(tween(220)) + slideInVertically(initialOffsetY = { -it / 2 }),
                            exit = fadeOut(tween(180)) + slideOutVertically(targetOffsetY = { -it / 2 })
                        ) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = Color(0xFF0D1628),
                                border = BorderStroke(1.dp, Color(0xFF7DD3FC).copy(alpha = 0.50f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 4.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        nyBundleNotice = null
                                        nyBundleDialogOpen = true
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(start = 10.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    LimitedEditionPlate(compact = true)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Midnight Frost 2027 Set",
                                            color = Color(0xFFE0F2FE),
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        OfferCountdownText(
                                            deadlineMs = PersonalizationCatalog.NEW_YEAR_2027_DEADLINE_MS,
                                            prefix = "Ends in ",
                                            color = Color(0xFFFDE68A),
                                            fontSize = 9.5.sp,
                                            onExpired = { nyBannerExpired = true }
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = Color(0xFFF59E0B),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable {
                                                nyBundleNotice = null
                                                nyBundleDialogOpen = true
                                            }
                                    ) {
                                        Text(
                                            text = "View",
                                            color = Color(0xFF0A0D16),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { onDismissNewYearBanner() },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = strings.commonClose,
                                            tint = Color(0xFFCBD5E1),
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Study Buddy upcoming exam alert (0–7 days away in local timezone)
                        androidx.compose.animation.AnimatedVisibility(
                            visible = upcomingExamAlert != null && !state.timer.isFullscreen
                        ) {
                            if (upcomingExamAlert != null) {
                                val (examTarget, daysLeft) = upcomingExamAlert
                                val alertText = when (daysLeft) {
                                    0 -> "Study Buddy Alert: Your ${examTarget.name} exam is today! Start revising now."
                                    1 -> "Study Buddy Alert: Your ${examTarget.name} exam is in 1 day! Start revising today."
                                    else -> "Study Buddy Alert: Your ${examTarget.name} exam is in $daysLeft days! Start revising today."
                                }
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = colors.cardSurfaceElevated.copy(alpha = 0.94f),
                                    border = BorderStroke(1.dp, colors.accentStart.copy(alpha = 0.45f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 4.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable { onSelectTab(StudyTab.PLAN) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                                    ) {
                                        BuddyRobotAvatar(
                                            skinId = state.personalization.equippedSkinId,
                                            designId = state.personalization.buddyDesignId,
                                            level = state.rankInfo.level,
                                            modifier = Modifier.size(28.dp)
                                        )
                                        Text(
                                            text = alertText,
                                            color = colors.textPrimary,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            lineHeight = 14.sp,
                                            maxLines = 2,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Icon(
                                            imageVector = Icons.Rounded.Event,
                                            contentDescription = null,
                                            tint = colors.accentStart,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }

                        AnimatedContent(
                            targetState = state.activeTab,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            transitionSpec = {
                                val tabs = StudyTab.entries
                                val forward = tabs.indexOf(targetState) >= tabs.indexOf(initialState)
                                val shift = if (forward) 1 else -1
                                (slideInHorizontally(
                                    animationSpec = spring(
                                        dampingRatio = 0.84f,
                                        stiffness = Spring.StiffnessMediumLow
                                    ),
                                    initialOffsetX = { shift * tabSlidePx }
                                ) + scaleIn(
                                    initialScale = 0.985f,
                                    animationSpec = tween(220, easing = FastOutSlowInEasing)
                                ) + fadeIn(tween(220, easing = FastOutSlowInEasing))) togetherWith
                                    (slideOutHorizontally(
                                        animationSpec = spring(
                                            dampingRatio = 0.88f,
                                            stiffness = Spring.StiffnessMediumLow
                                        ),
                                        targetOffsetX = { -shift * tabSlidePx }
                                    ) + scaleOut(
                                        targetScale = 0.985f,
                                        animationSpec = tween(170, easing = FastOutSlowInEasing)
                                    ) + fadeOut(tween(170, easing = FastOutSlowInEasing)))
                            },
                            label = "tabTransition"
                        ) { targetTab ->
                            when (targetTab) {
                                StudyTab.TIMER -> TimerScreen(
                                    state = state,
                                    onSelectMode = onSelectTimerMode,
                                    onDialDurationChange = onDialDurationChange,
                                    onSetFocusPreset = onSetFocusPreset,
                                    onSetBreakDuration = onSetBreakDuration,
                                    onStartOrResume = onStartOrResumeTimer,
                                    onPause = onPauseTimer,
                                    onReset = onResetTimer,
                                    onFinishCountUp = onFinishCountUp,
                                    onEnterFullscreen = { onSetFullscreen(true) },
                                    onSelectSubject = onSelectSubject,
                                    onAddSubject = onAddSubject,
                                    onDeleteSubject = onDeleteSubject,
                                    onSelectTask = onSelectTask,
                                    onAddQuickTask = onAddQuickTask,
                                    onNavigateToTasks = { onSelectTab(StudyTab.TASKS) },
                                    onSelectClockStyle = onSelectClockStyle,
                                    onSelectClockFont = onSelectClockFont,
                                    onSelectAmbientSound = onSelectAmbientSound,
                                    onAmbientVolumeChange = onAmbientVolumeChange,
                                    onSelectChimeTone = onSelectChimeTone,
                                    onPreviewChime = onPreviewChime,
                                    onToggleAutoPomodoro = onToggleAutoPomodoro,
                                    onToggleContinuousMode = onToggleContinuousMode,
                                    onToggleAutoFullscreen = onToggleAutoFullscreen,
                                    onExtendSession = onExtendSession,
                                    onSkipBreak = onSkipBreak,
                                    onToggleTaskCompleted = onToggleTaskCompleted,
                                    onSelectEnergyLevel = onSelectEnergyLevel,
                                    onToggleStrictMode = onToggleStrictMode,
                                    onToggleExamWeekMode = onToggleExamWeekMode,
                                    onPinExam = onPinExam,
                                    onTakeSmartBreak5m = onTakeSmartBreak5m,
                                    onSetAnchorTask = onSetAnchorTask,
                                    onToggleAnchorTaskCompleted = onToggleAnchorTaskCompleted,
                                    onUnlockCustomization = onUnlockCustomization,
                                    onOpenSpecialThemeDetail = {
                                        nyBundleNotice = null
                                        nyBundleDialogOpen = true
                                    },
                                    onOpenStudyRooms = {
                                        competeInitialTab = 1
                                        competeSheetOpen = true
                                    },
                                    onToggleFloatingBuddy = {
                                        val next = !state.personalization.floatingBuddyEnabled
                                        onToggleFloatingBuddy(next)
                                        toastMessage = if (next) "Floating StudyBuddy enabled" else "Floating StudyBuddy hidden"
                                    },
                                    onShowToast = { toastMessage = it }
                                )
                                StudyTab.INSIGHTS -> InsightsScreen(
                                    state = state,
                                    onApplyStreakFreeze = onApplyStreakFreeze,
                                    onOpenShop = { shopOpen = true },
                                    onOpenCompete = {
                                        competeInitialTab = 0
                                        competeSheetOpen = true
                                    },
                                    onWatchFreezeAd = onWatchFreezeAd,
                                    onOpenCalendar = {
                                        tasksSubTab = 2
                                        onSelectTab(StudyTab.TASKS)
                                    },
                                    onOpenPlan = {
                                        tasksSubTab = 1
                                        onSelectTab(StudyTab.TASKS)
                                    },
                                    onApplySmartSchedule = onApplySmartSchedule,
                                    onReportSaved = onReportSaved,
                                    onShowToast = { toastMessage = it }
                                )
                                StudyTab.TASKS, StudyTab.PLAN, StudyTab.CALENDAR -> Column(
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    // Sleek top segmented pill switcher: Tasks | Plan | Calendar
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 6.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(colors.pillBg)
                                            .padding(3.dp),
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        listOf(
                                            0 to strings.tabTasks,
                                            1 to strings.tabPlan,
                                            2 to strings.tabCalendar
                                        ).forEach { (idx, label) ->
                                            val selected = tasksSubTab == idx
                                            Surface(
                                                shape = RoundedCornerShape(11.dp),
                                                color = if (selected) colors.cardSurfaceElevated else Color.Transparent,
                                                border = if (selected) BorderStroke(1.dp, colors.accentStart.copy(alpha = 0.35f)) else null,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(11.dp))
                                                    .clickable {
                                                        hapticsHelper.tick()
                                                        tasksSubTab = idx
                                                    }
                                            ) {
                                                Text(
                                                    text = label,
                                                    color = if (selected) colors.accentStart else colors.textSecondary,
                                                    fontSize = 12.sp,
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                                    modifier = Modifier.padding(vertical = 8.dp)
                                                )
                                            }
                                        }
                                    }
                                    AnimatedContent(
                                        targetState = tasksSubTab,
                                        transitionSpec = {
                                            fadeIn(tween(180)) togetherWith fadeOut(tween(140))
                                        },
                                        modifier = Modifier.weight(1f),
                                        label = "tasksSubTabAnim"
                                    ) { sub ->
                                        when (sub) {
                                            1 -> PlanScreen(
                                                state = state,
                                                onSetDailyHours = onSetPlannerDailyHours,
                                                onToggleRestDay = onTogglePlannerRestDay,
                                                onSaveTarget = onSavePlannerTarget,
                                                onDeleteTarget = onDeletePlannerTarget,
                                                onStartStudyBlock = onStartStudyBlock,
                                                onConvertBlockToTask = onConvertBlockToTask,
                                                onApplySmartSchedule = onApplySmartSchedule,
                                                onShowToast = { toastMessage = it }
                                            )
                                            2 -> CalendarScreen(
                                                state = state,
                                                onSaveTask = onSaveTask,
                                                onToggleTaskCompleted = onToggleTaskCompleted,
                                                onFocusTask = onFocusTask,
                                                onSaveExam = onSaveExam,
                                                onDeleteExam = onDeletePlannerTarget,
                                                onUpdateDailyReminder = onUpdateDailyReminder,
                                                onShowToast = { toastMessage = it }
                                            )
                                            else -> TasksScreen(
                                                state = state,
                                                onUpdateGoalTitle = onUpdateGoalTitle,
                                                onLogQuickMinutes = onLogQuickMinutes,
                                                onSaveTask = onSaveTask,
                                                onSaveTaskFull = onSaveTaskFull,
                                                onToggleTaskCompleted = onToggleTaskCompleted,
                                                onDeleteTask = onDeleteTask,
                                                onRestoreTask = onRestoreTask,
                                                onFocusTask = onFocusTask,
                                                onAddSubject = onAddSubject,
                                                onTogglePinTop3Task = onTogglePinTop3Task,
                                                onShowToast = { toastMessage = it },
                                                quickAddFocusTrigger = quickAddFocusTrigger
                                            )
                                        }
                                    }
                                }
                                StudyTab.BLOCKER -> BlockerScreen(
                                    visible = true,
                                    wallpaperId = state.personalization.wallpaperId,
                                    isStrictFocusRunning = state.timer.isRunning &&
                                        state.timer.mode != TimerMode.BREAK &&
                                        state.timer.strictModeEnabled,
                                    studyFlowTodayMinutes = state.todayMinutes,
                                    embeddedInTab = true,
                                    onOpenPermissionsHub = { permissionsHubOpen = true },
                                    onEnableFocusBlocker = { onToggleFocusBlocker(true) },
                                    onClose = { onSelectTab(StudyTab.TIMER) }
                                )
                                StudyTab.MORE -> MoreScreen(
                                    state = state,
                                    onApplyLook = onApplyLook,
                                    onSelectPalette = onSelectPalette,
                                    onSelectAccent = onSelectAccent,
                                    onSelectWallpaper = onSelectWallpaper,
                                    onToggleDynamicSkyTint = onToggleDynamicSkyTint,
                                    onToggleAmbientParticles = onToggleAmbientParticles,
                                    onSelectClockStyle = onSelectClockStyle,
                                    onSelectClockFont = onSelectClockFont,
                                    onClaimQuestXp = onClaimQuestXp,
                                    onClaimBadgeXp = onClaimBadgeXp,
                                    onBuyOrEquipSkin = onBuyOrEquipSkin,
                                    onSelectBuddyDesign = onSelectBuddyDesign,
                                    onPurchaseStreakFreeze = onPurchaseStreakFreeze,
                                    onSelectLanguage = onSelectLanguage,
                                    onToggleAlerts = onToggleAlerts,
                                    onSelectChimeTone = onSelectChimeTone,
                                    onPreviewChime = onPreviewChime,
                                    onSelectAmbientSound = onSelectAmbientSound,
                                    onPreviewAmbient3s = onPreviewAmbient3s,
                                    onPreviewChime3s = onPreviewChime3s,
                                    onStopAudioPreview = onStopAudioPreview,
                                    onToggleHaptics = onToggleHaptics,
                                    onUnlockCustomization = onUnlockCustomization,
                                    onUnlockAllLooks = onUnlockAllLooks,
                                    onGoogleSignIn = onGoogleSignIn,
                                    onEmailSignIn = onEmailSignIn,
                                    onEmailSignUp = onEmailSignUp,
                                    onEmailForgotPassword = onEmailForgotPassword,
                                    onSignOut = onSignOut,
                                    onDeleteAccount = onDeleteAccount,
                                    hasUnsyncedChanges = hasUnsyncedChanges,
                                    requiresPasswordReauth = requiresPasswordReauth,
                                    onToggleExamWeekMode = onToggleExamWeekMode,
                                    onOpenUsernameEditor = {
                                        competeInitialTab = 2
                                        competeSheetOpen = true
                                    },
                                    onUpdateProfileDetails = onUpdateProfileDetails,
                                    onUnlockPromoBadge = onUnlockPromoBadge,
                                    onOpenGuide = { replayTourOpen = true },
                                    onOpenBlocker = { onSelectTab(StudyTab.BLOCKER) },
                                    onOpenPermissionsHub = { permissionsHubOpen = true },
                                    onToggleFloatingBuddy = onToggleFloatingBuddy,
                                    onToggleFocusBlocker = onToggleFocusBlocker,
                                    onCheckForUpdates = onCheckForUpdates,
                                    onResetAllData = onResetAllData,
                                    onWatchXpAd = onWatchXpAd,
                                    requestedSection = requestedMoreSection,
                                    onConsumeRequestedSection = { requestedMoreSection = null },
                                    onOpenSpecialThemeDetail = {
                                        nyBundleNotice = null
                                        nyBundleDialogOpen = true
                                    },
                                    onOpenStudyRooms = {
                                        competeInitialTab = 1
                                        competeSheetOpen = true
                                    },
                                    onShowToast = { toastMessage = it }
                                )
                            }
                        }
                    }

                    // Collapsible Study Buddy anchored cleanly above the floating dock (hidden in fullscreen or tour)
                    if (!state.timer.isFullscreen && !showTour) {
                        StudyBuddyChatBubble(
                            visible = state.buddyBubbleOpen && !state.buddyCollapsed,
                            verticalOffsetDp = state.buddyVerticalOffsetDp,
                            todayMinutes = state.todayMinutes,
                            dailyGoalMinutes = state.dailyGoalMinutes,
                            streakDays = state.streakDays,
                            tasks = state.tasks,
                            onStartNextTask = onStart25mSprint,
                            onDismiss = { onSetBuddyBubbleOpen(false) },
                            modifier = Modifier.align(Alignment.BottomEnd)
                        )

                        StudyBuddyOverlay(
                            activeTab = state.activeTab,
                            isCollapsed = state.buddyCollapsed,
                            isBubbleOpen = state.buddyBubbleOpen,
                            verticalOffsetDp = state.buddyVerticalOffsetDp,
                            todayMinutes = state.todayMinutes,
                            streakDays = state.streakDays,
                            onToggleCollapsed = onToggleBuddyCollapsed,
                            onToggleBubble = onSetBuddyBubbleOpen,
                            onVerticalOffsetChange = onBuddyOffsetChange,
                            modifier = Modifier.align(Alignment.BottomEnd),
                            skinId = state.personalization.equippedSkinId,
                            designId = state.personalization.buddyDesignId,
                            userLevel = state.rankInfo.level,
                            isTimerRunning = state.timer.isRunning,
                            justCompletedSession = state.lastCompletedSession != null,
                            focusProgress = state.timer.progress
                        )

                        // Floating 5-tab pill dock inside the weighted area (never under AdMob banner)
                        FloatingBottomDock(
                            activeTab = state.activeTab,
                            onSelectTab = { tab ->
                                blockerOpen = false
                                onSelectTab(tab)
                            },
                            isBlockerActive = state.activeTab == StudyTab.BLOCKER || blockerOpen,
                            onOpenBlocker = {
                                blockerOpen = false
                                onSelectTab(StudyTab.BLOCKER)
                            },
                            modifier = Modifier.align(Alignment.BottomCenter)
                        )
                    }

                    // Subtle inline toast pill above the dock
                    androidx.compose.animation.AnimatedVisibility(
                        visible = toastMessage != null,
                        enter = fadeIn(tween(160)),
                        exit = fadeOut(tween(180)),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 86.dp, start = 24.dp, end = 24.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .liquidGlassSurface(
                                    cornerRadius = 50.dp,
                                    elevated = true,
                                    accentTint = colors.accentStart
                                )
                        ) {
                            Text(
                                text = toastMessage.orEmpty(),
                                color = colors.textPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                            )
                        }
                    }

                    // Compact Liquid Glass XP Shop modal with spring slide-up + frosted backdrop fade
                    androidx.compose.animation.AnimatedVisibility(
                        visible = shopOpen,
                        enter = fadeIn(tween(200, easing = FastOutSlowInEasing)) +
                            slideInVertically(
                                initialOffsetY = { it / 10 },
                                animationSpec = spring(
                                    dampingRatio = 0.82f,
                                    stiffness = Spring.StiffnessMediumLow
                                )
                            ),
                        exit = fadeOut(tween(170, easing = FastOutSlowInEasing)) +
                            slideOutVertically(
                                targetOffsetY = { it / 12 },
                                animationSpec = tween(170)
                            ),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        LiquidModalBackdrop(
                            onDismiss = { shopOpen = false },
                            modifier = Modifier.fillMaxSize()
                        ) {
                            GlassCard(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .widthIn(max = 340.dp)
                                    .padding(horizontal = 20.dp)
                                    .clickable(enabled = false) {},
                                shape = RoundedCornerShape(24.dp),
                                elevated = true
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Storefront,
                                            contentDescription = null,
                                            tint = colors.accentStart,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            text = strings.xpShopTitle,
                                            color = colors.textPrimary,
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(RoundedCornerShape(50))
                                            .background(colors.pillBg)
                                            .clickable { shopOpen = false },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = strings.commonClose,
                                            tint = colors.textSecondary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "${strings.xpShopBalancePrefix}: ${state.spendableXp} XP",
                                    color = colors.warning,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                val ownedShields = state.insights.streakFreezes.coerceIn(0, 2)
                                val atShieldCap = ownedShields >= 2
                                Text(
                                    text = "${strings.xpShopFreezesOwnedPrefix}: $ownedShields / 2",
                                    color = colors.textSecondary,
                                    fontSize = 12.5.sp,
                                    lineHeight = 18.sp
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                if (atShieldCap) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = Color(0xFF38BDF8).copy(alpha = if (colors.isDark) 0.16f else 0.12f),
                                        border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.42f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 11.dp),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Shield,
                                                contentDescription = null,
                                                tint = if (colors.isDark) Color(0xFF7DD3FC) else Color(0xFF0284C7),
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "Max Shields Owned (2/2)",
                                                color = if (colors.isDark) Color(0xFFBAE6FD) else Color(0xFF0369A1),
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                } else {
                                    GradientPillButton(
                                        onClick = {
                                            val ok = onPurchaseStreakFreeze()
                                            if (ok) {
                                                toastMessage = strings.xpShopFreezeAdded
                                            } else {
                                                toastMessage = strings.xpShopNeedXpFmt.format(PersonalizationCatalog.STREAK_FREEZE_COST_XP)
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = strings.xpShopBuyFreezeFmt.format(PersonalizationCatalog.STREAK_FREEZE_COST_XP),
                                            color = Color.White,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                                val xpAdsLeft = state.xpAdsLeftInWindow
                                Spacer(modifier = Modifier.height(8.dp))
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(50))
                                        .clickable(enabled = xpAdsLeft > 0) {
                                            onWatchXpAd()
                                        },
                                    shape = RoundedCornerShape(50),
                                    color = if (xpAdsLeft > 0) {
                                        colors.accentStart.copy(alpha = 0.14f)
                                    } else {
                                        colors.pillBg
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        if (xpAdsLeft > 0) {
                                            colors.accentStart.copy(alpha = 0.42f)
                                        } else {
                                            colors.cardBorder
                                        }
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PlayCircle,
                                            contentDescription = null,
                                            tint = if (xpAdsLeft > 0) colors.accentStart else colors.textSecondary.copy(alpha = 0.72f),
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.size(6.dp))
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(
                                                text = strings.adWatchXpBtn,
                                                color = if (xpAdsLeft > 0) colors.textPrimary else colors.textSecondary.copy(alpha = 0.72f),
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                            Text(
                                                text = if (xpAdsLeft > 0) {
                                                    if (state.xpAdsResetInHours > 0) {
                                                        String.format(
                                                            strings.adWindowLeftFmt,
                                                            xpAdsLeft,
                                                            AdManager.MAX_XP_ADS_PER_WINDOW,
                                                            state.xpAdsResetInHours
                                                        )
                                                    } else {
                                                        String.format(
                                                            strings.adLeftTodayFmt,
                                                            xpAdsLeft,
                                                            AdManager.MAX_XP_ADS_PER_WINDOW
                                                        )
                                                    }
                                                } else {
                                                    String.format(
                                                        strings.adWindowCapReachedFmt,
                                                        state.xpAdsResetInHours.coerceAtLeast(1)
                                                    )
                                                },
                                                color = colors.textSecondary,
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Medium,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }
                                val shopNyAvailable = PersonalizationCatalog.isNewYearSetAvailable(state.personalization) && !nyBannerExpired
                                if (shopNyAvailable) {
                                    val shopNyUnlocked = PersonalizationCatalog.isNewYearSetUnlocked(state.personalization)
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = Color(0xFF0D1628),
                                        border = BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.55f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(16.dp))
                                            .clickable {
                                                shopOpen = false
                                                nyBundleNotice = null
                                                nyBundleDialogOpen = true
                                            }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            BuddyRobotAvatar(
                                                skinId = PersonalizationCatalog.NEW_YEAR_2027_THEME_ID,
                                                designId = "winter_scarf",
                                                level = state.rankInfo.level,
                                                modifier = Modifier.size(34.dp)
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    LimitedEditionPlate(compact = true)
                                                    Text(
                                                        text = "Midnight Frost",
                                                        color = Color(0xFFF8FAFC),
                                                        fontSize = 11.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                Spacer(modifier = Modifier.height(2.dp))
                                                if (shopNyUnlocked) {
                                                    Text(
                                                        text = "Owned · Tap to equip",
                                                        color = Color(0xFF34D399),
                                                        fontSize = 9.5.sp,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                } else {
                                                    OfferCountdownText(
                                                        deadlineMs = PersonalizationCatalog.NEW_YEAR_2027_DEADLINE_MS,
                                                        prefix = "Ends in ",
                                                        color = Color(0xFFFDE68A),
                                                        fontSize = 9.5.sp,
                                                        onExpired = { nyBannerExpired = true }
                                                    )
                                                }
                                            }
                                            Icon(
                                                imageVector = Icons.Rounded.ChevronRight,
                                                contentDescription = null,
                                                tint = Color(0xFFFDE68A),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(50))
                                        .clickable {
                                            shopOpen = false
                                            onSelectTab(StudyTab.MORE)
                                        },
                                    shape = RoundedCornerShape(50),
                                    color = colors.pillBg,
                                    border = BorderStroke(1.dp, colors.cardBorder)
                                ) {
                                    Box(
                                        modifier = Modifier.padding(vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = strings.xpShopOpenFull,
                                            color = colors.textPrimary,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }
                    }
                    // Liquid Glass "Update Available" dialog (Play / itch.io version.json check)
                    androidx.compose.animation.AnimatedVisibility(
                        visible = availableUpdate != null && !showSplash,
                        enter = fadeIn(tween(200, easing = FastOutSlowInEasing)) +
                            slideInVertically(
                                initialOffsetY = { it / 12 },
                                animationSpec = spring(
                                    dampingRatio = 0.82f,
                                    stiffness = Spring.StiffnessMediumLow
                                )
                            ),
                        exit = fadeOut(tween(170, easing = FastOutSlowInEasing)) +
                            slideOutVertically(
                                targetOffsetY = { it / 14 },
                                animationSpec = tween(170)
                            ),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        val updateInfo = availableUpdate
                        if (updateInfo != null) {
                            LiquidModalBackdrop(
                                onDismiss = onDismissUpdate,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                GlassCard(
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .widthIn(max = 340.dp)
                                        .padding(horizontal = 20.dp)
                                        .clickable(enabled = false) {},
                                    shape = RoundedCornerShape(24.dp),
                                    elevated = true
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.SystemUpdate,
                                                contentDescription = null,
                                                tint = colors.accentStart,
                                                modifier = Modifier.size(22.dp)
                                            )
                                            Text(
                                                text = strings.updateAvailableTitle,
                                                color = colors.textPrimary,
                                                fontSize = 18.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(RoundedCornerShape(50))
                                                .background(colors.pillBg)
                                                .clickable { onDismissUpdate() },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = strings.commonClose,
                                                tint = colors.textSecondary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = String.format(
                                            strings.updateAvailableBodyFmt,
                                            updateInfo.latestVersion,
                                            updateInfo.currentVersion
                                        ),
                                        color = colors.textSecondary,
                                        fontSize = 13.sp,
                                        lineHeight = 19.sp
                                    )
                                    if (!updateInfo.releaseNotes.isNullOrBlank()) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Surface(
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(14.dp),
                                            color = colors.pillBg,
                                            border = BorderStroke(1.dp, colors.cardBorder)
                                        ) {
                                            Text(
                                                text = updateInfo.releaseNotes,
                                                color = colors.textPrimary,
                                                fontSize = 12.sp,
                                                lineHeight = 17.sp,
                                                modifier = Modifier.padding(12.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(14.dp))
                                    GradientPillButton(
                                        onClick = {
                                            val opened = com.mayank.studyflow.AppUpdateChecker.openUpdateTarget(context, updateInfo)
                                            if (!opened) {
                                                toastMessage = strings.updateOfflineToast
                                            }
                                            onDismissUpdate()
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = strings.updateNowBtn,
                                            color = Color.White,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(50))
                                            .clickable { onDismissUpdate() },
                                        shape = RoundedCornerShape(50),
                                        color = colors.pillBg,
                                        border = BorderStroke(1.dp, colors.cardBorder)
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(vertical = 10.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = strings.updateLaterBtn,
                                                color = colors.textPrimary,
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Bottom area strictly BELOW the dock hosting the native AdMob Adaptive Banner
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.bannerBg)
                        .navigationBarsPadding(),
                    contentAlignment = Alignment.Center
                ) {
                    bannerContent()
                }
            }

            // Immersive Fullscreen Focus overlay (covers header, dock, buddy, and banner)
            FullscreenFocusOverlay(
                visible = state.timer.isFullscreen,
                timer = state.timer,
                subjectName = activeSubject?.name,
                subjectColor = activeSubjectColor,
                wallpaperId = state.personalization.wallpaperId,
                dynamicSkyTintEnabled = state.personalization.dynamicSkyTintEnabled,
                ambientParticlesEnabled = state.personalization.ambientParticlesEnabled,
                celebrationBurstTrigger = state.celebrationBurstTrigger,
                ghostPaceFraction = state.insights.ghostPace.paceFractionOfGoal,
                buddySkinId = state.personalization.equippedSkinId,
                buddyDesignId = state.personalization.buddyDesignId,
                userLevel = state.rankInfo.level,
                onStartOrResume = onStartOrResumeTimer,
                onPause = onPauseTimer,
                onReset = onResetTimer,
                onFinishCountUp = onEndAndSaveSession,
                onExitStrictEarly = onExitStrictEarly,
                onExitFullscreen = { onSetFullscreen(false) },
                onToggleSoundMuted = onToggleSoundMuted,
                onSelectAmbientSound = onSelectAmbientSound,
                onAmbientVolumeChange = onAmbientVolumeChange,
                onSelectChimeTone = onSelectChimeTone,
                onPreviewChime = onPreviewChime,
                onTakeSmartBreak5m = onTakeSmartBreak5m,
                onExtendSession = onExtendSession,
                onSkipBreak = onSkipBreak
            )

            // 60-120fps Confetti celebration + Session Complete summary sheet
            SessionCompleteOverlay(
                summary = state.lastCompletedSession,
                breakDurationMinutes = state.timer.breakDurationMinutes,
                onStartBreak = onStartBreakAfterComplete,
                onDismiss = onDismissSessionComplete,
                onDoubleXpWithAd = onWatchDoubleXpAd,
                onScheduleRevision = onScheduleRevision,
                onSelectReflection = onSelectReflection,
                onRateFocusQuality = onRateFocusQuality,
                onShareProgressCard = {
                    val posterTheme = PosterThemeColors(
                        bgTop = colors.bgPrimary.toArgb(),
                        bgMid = colors.bgSecondary.toArgb(),
                        bgBottom = colors.bgPrimary.toArgb(),
                        cardFill = colors.cardSurfaceElevated.toArgb(),
                        cardStroke = colors.cardBorder.toArgb(),
                        inkPrimary = colors.textPrimary.toArgb(),
                        inkSecondary = colors.textSecondary.toArgb(),
                        accentStart = colors.accentStart.toArgb(),
                        accentEnd = colors.accentEnd.toArgb(),
                        isLight = colors.isLight
                    )
                    rootScope.launch {
                        val res = withContext(Dispatchers.Default) {
                            DailyMomentumCardGenerator.shareDailyCardPng(
                                context = context,
                                todayMinutes = state.todayMinutes,
                                dailyGoalMinutes = state.dailyGoalMinutes,
                                streakDays = state.streakDays,
                                focusScore = state.insights.focusScore,
                                level = state.rankInfo.level,
                                rankName = state.rankInfo.rankName,
                                isLightStyle = colors.isLight,
                                weeklyMinutes = state.insights.thisWeekReport.dailyMinutes,
                                weeklyLabels = state.insights.thisWeekReport.dayLabels,
                                themeColors = posterTheme
                            )
                        }
                        res.onFailure { toastMessage = strings.dailyCardFailed }
                    }
                }
            )

            // Calm Liquid Glass Welcome Back modal after > 15s away during an active Focus sprint
            WelcomeBackOverlay(
                visible = state.welcomeBackPrompt && !state.timer.isFullscreen,
                skinId = state.personalization.equippedSkinId,
                userLevel = state.rankInfo.level,
                onResumeSprint = onWelcomeBackResume,
                onRestartSprint = onWelcomeBackRestart
            )

            // Compete / Global Leaderboard, Study Circles & @username Sheet
            CompeteRoomsSheet(
                visible = competeSheetOpen,
                initialTab = competeInitialTab,
                state = state,
                onRefreshLeaderboard = onRefreshLeaderboard,
                onClaimUsername = onClaimUsername,
                onCreateRoom = onCreateRoom,
                onCreateRoomConfig = onCreateRoomConfig,
                onJoinRoom = onJoinRoom,
                onRefreshRoom = onRefreshRoom,
                onLeaveRoom = onLeaveRoom,
                onNudgeMember = onNudgeMember,
                publicRoomCounts = publicRoomCounts,
                publicRoomDirectory = publicRoomDirectory,
                onRefreshPublicRooms = onRefreshPublicRooms,
                onJoinPublicRoom = onJoinPublicRoom,
                onUpdateRoomAdmin = onUpdateRoomAdmin,
                onRemoveRoomMember = onRemoveRoomMember,
                onSendRoomReaction = onSendRoomReaction,
                onGoogleSignIn = onGoogleSignIn,
                onDismiss = { competeSheetOpen = false }
            )

            // Shimmering Badges Showcase Sheet launched from Header Trophy button
            if (badgesSheetOpen) {
                BadgesShowcaseModalSheet(
                    state = state,
                    onClaimBadgeXp = onClaimBadgeXp,
                    onShowToast = { toastMessage = it },
                    onDismiss = { badgesSheetOpen = false }
                )
            }

            // XP Rules & Daily Cap modal (triggered by tapping top XP strip)
            if (xpRulesDialogOpen) {
                Dialog(onDismissRequest = { xpRulesDialogOpen = false }) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = colors.cardSurfaceElevated,
                        border = BorderStroke(1.dp, colors.accentStart.copy(alpha = 0.42f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "How XP Works",
                                    color = colors.textPrimary,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = colors.accentStart.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = "${state.dailyXp}/${state.dailyXpCap} today",
                                        color = colors.accentStart,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            Text(
                                text = "Earn XP from deep focus and consistency. Daily progress resets strictly at 12:00 AM local time.",
                                color = colors.textSecondary,
                                fontSize = 11.5.sp,
                                lineHeight = 16.sp
                            )
                            val xpRules = listOf(
                                Triple("Deep Focus Study", "+10 XP / 10 min", "60 XP/hr · cap scales with daily goal (${state.dailyXpCap} XP)"),
                                Triple("25-min Pomodoro Bonus", "+15 XP", "Completed 25m+ sessions (up to 6/day)"),
                                Triple("Daily Streak Milestone", "+30 XP", "3d, 7d, 14d, 21d & 30d+ streaks"),
                                Triple("Tasks & Weekly Quests", "+25 to +75 XP", "Bonus XP for completing plans & goals"),
                                Triple("Rewarded Video Ad", "+30 XP", "Optional short ad (max 3/day)")
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(colors.pillBg)
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(9.dp)
                            ) {
                                xpRules.forEach { (title, value, sub) ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                            Text(
                                                text = title,
                                                color = colors.textPrimary,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = sub,
                                                color = colors.textSecondary,
                                                fontSize = 10.5.sp
                                            )
                                        }
                                        Text(
                                            text = value,
                                            color = colors.accentStart,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "Daily Focus Cap: ${state.dailyXpCap} XP/day (${StudyFlowUiState.formatMinutesCompact(state.dailyGoalMinutes)} goal) · Resets 12:00 AM",
                                color = colors.textSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = colors.accentStart,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { xpRulesDialogOpen = false }
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Got It",
                                        color = Color.White,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Single Source of Truth: Midnight Frost 2027 Showcase & Unlock modal
            if (nyBundleDialogOpen) {
                SpecialThemeDetailDialog(
                    state = state,
                    notice = nyBundleNotice,
                    onDismiss = { nyBundleDialogOpen = false },
                    onEquip = {
                        onEquipNewYearBundle()
                        toastMessage = "Midnight Frost 2027 set equipped!"
                        nyBundleDialogOpen = false
                    },
                    onUnlock = {
                        val reqStatus = PersonalizationCatalog.newYearRequirementStatus(state)
                        when (
                            onUnlockCustomization(
                                "look",
                                PersonalizationCatalog.NEW_YEAR_2027_BUNDLE_ID,
                                PersonalizationCatalog.NEW_YEAR_2027_COST_XP
                            )
                        ) {
                            "unlocked", "already_unlocked" -> {
                                toastMessage = "Midnight Frost 2027 unlocked & equipped!"
                                nyBundleDialogOpen = false
                            }
                            "requirements_not_met" -> {
                                nyBundleNotice = "Complete all 4 goals above (${reqStatus.metCount}/4 done)."
                            }
                            "insufficient_xp" -> {
                                nyBundleNotice = "Need ${PersonalizationCatalog.NEW_YEAR_2027_COST_XP} XP to unlock this set."
                            }
                            "expired" -> {
                                nyBundleNotice = "This limited-edition offer ended on 10 Jan 2027."
                                nyBannerExpired = true
                            }
                        }
                    }
                )
            }

            // Full-screen pure Compose Canvas theme-aware splash (waits until Firebase Auth finishes restoring)
            SplashScreen(
                visible = showSplash,
                canDismiss = canDismissSplash,
                onFinished = onSplashFinished
            )

            // First-launch full-screen 14-language selector with instant live preview
            androidx.compose.animation.AnimatedVisibility(
                visible = showLanguagePicker,
                enter = fadeIn(tween(260, easing = FastOutSlowInEasing)),
                exit = fadeOut(tween(220, easing = FastOutSlowInEasing))
            ) {
                LanguagePickerScreen(
                    selectedCode = state.personalization.languageCode,
                    isFirstLaunch = true,
                    onSelectPreview = { code -> onSelectLanguage(code) },
                    onConfirm = { code -> onConfirmLanguageSelection(code) }
                )
            }

            // Automatic full-page guided feature tour hosted by Study Buddy (Timer -> More)
            StudyBuddyTourOverlay(
                visible = showTour,
                skinId = state.personalization.equippedSkinId,
                userLevel = state.rankInfo.level,
                onSelectTab = onSelectTab,
                onFinished = {
                    replayTourOpen = false
                    onMarkTourCompleted()
                }
            )

            // Full-screen editorial Red & White welcome & auth page (Google + Email + Guest)
            OnboardingGuideOverlay(
                visible = showGuide,
                isSigningIn = state.cloudAccount.isBusy,
                authErrorMessage = state.cloudAccount.statusMessage,
                onContinueGoogle = { hours, tags ->
                    pendingAuthHours = hours
                    pendingAuthTags = tags
                    pendingAuthOnboarding = true
                    onGoogleSignIn()
                },
                onEmailSignIn = { email, password ->
                    pendingAuthHours = 2
                    pendingAuthTags = emptyList()
                    pendingAuthOnboarding = true
                    onEmailSignIn(email, password)
                },
                onEmailSignUp = { name, email, password ->
                    pendingAuthHours = 2
                    pendingAuthTags = emptyList()
                    pendingAuthOnboarding = true
                    onEmailSignUp(name, email, password)
                },
                onEmailForgotPassword = onEmailForgotPassword,
                onCompleteGuest = { hours, tags ->
                    pendingAuthOnboarding = false
                    guideOpen = false
                    onCompleteOnboardingSetup(hours, tags)
                },
                onDismiss = {
                    pendingAuthOnboarding = false
                    guideOpen = false
                    onMarkOnboardingSeen()
                }
            )

            // Dedicated full-page Profile & live @username setup shown automatically after sign-in
            ProfileSetupScreen(
                visible = showProfileSetup,
                initialDisplayName = state.personalization.displayName
                    .ifBlank { state.cloudAccount.displayName.orEmpty() },
                initialUsername = state.personalization.username,
                initialGender = state.personalization.gender,
                initialStudyTrack = state.personalization.studyTrack
                    .ifBlank { state.personalization.examTag },
                initialDailyGoalHours = (state.dailyGoalMinutes / 60).coerceIn(1, 20),
                wallpaperId = state.personalization.wallpaperId,
                onCheckUsernameAvailability = onCheckUsernameAvailability,
                onCompleteSetup = onCompleteUserProfile
            )

            // Dedicated Regain-style Focus Blocker (Apps, Reels/Shorts, Daily Limits, Strict Mode)
            BlockerScreen(
                visible = blockerOpen && !showPermissionsSetup,
                wallpaperId = state.personalization.wallpaperId,
                isStrictFocusRunning = state.timer.isRunning &&
                    state.timer.mode != TimerMode.BREAK &&
                    state.timer.strictModeEnabled,
                studyFlowTodayMinutes = state.todayMinutes,
                onOpenPermissionsHub = { permissionsHubOpen = true },
                onEnableFocusBlocker = { onToggleFocusBlocker(true) },
                onClose = { blockerOpen = false }
            )

            // Optional Permissions Hub shown once after onboarding/profile/tour (always skippable)
            // and accessible anytime from More -> Settings / Blocker
            PermissionsSetupScreen(
                visible = showPermissionsSetup,
                wallpaperId = state.personalization.wallpaperId,
                isFromSettings = permissionsHubOpen && state.personalization.permissionsSetupSeen,
                onDoneOrSkip = {
                    permissionsHubOpen = false
                    onMarkPermissionsSetupSeen()
                }
            )
        }
    }
    }
}

/**
 * Returns the nearest upcoming exam target occurring within 0..7 calendar days
 * in the device's local timezone (midnight-to-midnight comparison avoids UTC/DST drift).
 */
private fun findNearestUpcomingExamAlert(
    targets: List<com.mayank.studyflow.data.PlannerTarget>
): Pair<com.mayank.studyflow.data.PlannerTarget, Int>? {
    if (targets.isEmpty()) return null
    val todayCal = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val todayMs = todayCal.timeInMillis
    return targets
        .mapNotNull { target ->
            val parts = target.examDateKey.trim().split("-")
            if (parts.size != 3) return@mapNotNull null
            val year = parts[0].toIntOrNull() ?: return@mapNotNull null
            val month = parts[1].toIntOrNull() ?: return@mapNotNull null
            val day = parts[2].toIntOrNull() ?: return@mapNotNull null
            if (month !in 1..12 || day !in 1..31) return@mapNotNull null
            val examCal = Calendar.getInstance().apply {
                clear()
                set(Calendar.YEAR, year)
                set(Calendar.MONTH, month - 1)
                set(Calendar.DAY_OF_MONTH, day)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val diffDays = ((examCal.timeInMillis - todayMs) / 86_400_000.0).roundToInt()
            if (diffDays in 0..7) target to diffDays else null
        }
        .minByOrNull { it.second }
}
