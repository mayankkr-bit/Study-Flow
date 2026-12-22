package com.mayank.studyflow

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.mayank.studyflow.ads.AdMobBannerBar
import com.mayank.studyflow.ads.AdMobManager
import com.mayank.studyflow.audio.SoundEngine
import com.mayank.studyflow.data.AppTab
import com.mayank.studyflow.data.MoreSubTab
import com.mayank.studyflow.data.TimerMode
import com.mayank.studyflow.service.TimerService
import com.mayank.studyflow.service.TimerStateHolder
import com.mayank.studyflow.ui.components.BreakPostureDialog
import com.mayank.studyflow.ui.components.BuddyMood
import com.mayank.studyflow.ui.components.LanguagePickerOverlay
import com.mayank.studyflow.ui.components.OnboardingOverlay
import com.mayank.studyflow.ui.components.SessionCompleteSheet
import com.mayank.studyflow.ui.components.StreakRescueBanner
import com.mayank.studyflow.ui.components.StudyBuddyOverlay
import com.mayank.studyflow.ui.components.TopHeaderBar
import com.mayank.studyflow.ui.screens.CalendarScreen
import com.mayank.studyflow.ui.screens.FocusScreen
import com.mayank.studyflow.ui.screens.InsightsScreen
import com.mayank.studyflow.ui.screens.MoreScreen
import com.mayank.studyflow.ui.screens.PlanScreen
import com.mayank.studyflow.ui.screens.TasksScreen
import com.mayank.studyflow.ui.theme.LocalStudyPalette
import com.mayank.studyflow.ui.theme.StudyFlowBackdrop
import com.mayank.studyflow.ui.theme.StudyFlowTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        AdMobManager.initialize(this)

        val repo = (application as StudyFlowApp).repository

        setContent {
            val state by repo.state.collectAsState()
            val timer by TimerStateHolder.timer.collectAsState()

            StudyFlowTheme(
                accentTheme = state.accentTheme,
                surfacePalette = state.surfacePalette,
                isDark = state.isDarkMode,
                studyFont = state.studyFont
            ) {
                StudyFlowRoot(
                    activity = this,
                    state = state,
                    timer = timer,
                    onStartService = { mode, mins ->
                        val fresh = repo.state.value
                        val intent = Intent(this, TimerService::class.java).apply {
                            action = TimerService.ACTION_START
                            putExtra(TimerService.EXTRA_MODE, mode.name)
                            putExtra(TimerService.EXTRA_TOTAL_SECONDS, mins * 60)
                            putExtra(TimerService.EXTRA_AMBIENT, fresh.ambientSound.id)
                            putExtra(TimerService.EXTRA_VOLUME, fresh.ambientVolume)
                            putExtra(TimerService.EXTRA_CHIME, fresh.chimeSound.id)
                            putExtra(TimerService.EXTRA_SOUND_ENABLED, fresh.soundEnabled)
                            putExtra(TimerService.EXTRA_TASK_ID, fresh.activeTaskId)
                            putExtra(TimerService.EXTRA_SUBJECT_ID, fresh.activeSubjectId)
                        }
                        ContextCompat.startForegroundService(this, intent)
                    },
                    onServiceAction = { action, record ->
                        val intent = Intent(this, TimerService::class.java).apply {
                            this.action = action
                            putExtra(TimerService.EXTRA_RECORD, record)
                            putExtra(TimerService.EXTRA_AMBIENT, repo.state.value.ambientSound.id)
                            putExtra(TimerService.EXTRA_VOLUME, repo.state.value.ambientVolume)
                            putExtra(TimerService.EXTRA_CHIME, repo.state.value.chimeSound.id)
                            putExtra(TimerService.EXTRA_SOUND_ENABLED, repo.state.value.soundEnabled)
                        }
                        startService(intent)
                    },
                    repo = repo
                )
            }
        }
    }
}

@Composable
private fun StudyFlowRoot(
    activity: ComponentActivity,
    state: com.mayank.studyflow.data.StudyFlowState,
    timer: com.mayank.studyflow.service.ActiveTimerSnapshot,
    onStartService: (TimerMode, Int) -> Unit,
    onServiceAction: (String, Boolean) -> Unit,
    repo: com.mayank.studyflow.data.StudyFlowRepository
) {
    val ctx = LocalContext.current
    val p = LocalStudyPalette.current

    var currentTab by remember { mutableStateOf(AppTab.TIMER) }
    var moreInitialSubTab by remember { mutableStateOf(MoreSubTab.REWARDS) }
    var moreNavVersion by remember { mutableLongStateOf(0L) }
    var isScrolling by remember { mutableStateOf(false) }
    var showBreakCoachDialog by remember { mutableStateOf(false) }
    var lastCelebratedTrigger by remember { mutableLongStateOf(0L) }
    var showCompleteSheet by remember { mutableStateOf(false) }

    // Notification permission state
    var notificationsGranted by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        )
    }
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        notificationsGranted = granted
        repo.setNotificationsEnabled(granted)
    }

    // Sensor tilt parallax for Clock Dial
    var tiltX by remember { mutableFloatStateOf(0f) }
    var tiltY by remember { mutableFloatStateOf(0f) }
    DisposableEffect(state.clockTiltEnabled) {
        val sm = ctx.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val accel = sm?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                tiltX = (tiltX * 0.85f) + ((event.values[0] / 9.8f).coerceIn(-1f, 1f) * 0.15f)
                tiltY = (tiltY * 0.85f) + ((event.values[1] / 9.8f - 0.5f).coerceIn(-1f, 1f) * 0.15f)
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }
        if (state.clockTiltEnabled && accel != null) {
            sm.registerListener(listener, accel, SensorManager.SENSOR_DELAY_UI)
        }
        onDispose { sm?.unregisterListener(listener) }
    }

    // Trigger Session Complete celebration sheet + Auto-Pomodoro transition
    LaunchedEffect(timer.sessionCompletedTrigger) {
        if (timer.sessionCompletedTrigger > 0L && timer.sessionCompletedTrigger != lastCelebratedTrigger) {
            lastCelebratedTrigger = timer.sessionCompletedTrigger
            showCompleteSheet = true
            if (state.autoPomodoro && timer.lastCompletedMode == TimerMode.FOCUS) {
                onStartService(TimerMode.BREAK, state.lastBreakMinutes)
            }
        }
    }

    val buddyMood = when {
        timer.isPaused -> BuddyMood.PAUSED
        timer.isRunning -> BuddyMood.FOCUS
        showCompleteSheet -> BuddyMood.COMPLETED
        else -> BuddyMood.FOCUS
    }

    fun sendTestAlert() {
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val chId = "studyflow_alerts"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && nm.getNotificationChannel(chId) == null) {
            nm.createNotificationChannel(NotificationChannel(chId, "StudyFlow Reminders", NotificationManager.IMPORTANCE_HIGH))
        }
        val n = NotificationCompat.Builder(ctx, chId)
            .setSmallIcon(R.drawable.ic_stat_studyflow)
            .setContentTitle("StudyFlow Study Alert")
            .setContentText("Notifications are working! Time to stay consistent.")
            .setAutoCancel(true)
            .build()
        runCatching { nm.notify(2025, n) }
        Toast.makeText(ctx, "Test alert sent!", Toast.LENGTH_SHORT).show()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Animated/Procedural 27-wallpaper backdrop
        StudyFlowBackdrop(wallpaper = state.wallpaper, isDark = state.isDarkMode)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Persistent Top Header Bar (Logo + StudyFlow + Today + 5-tier Flame + Enable Alerts + XP Strip)
            TopHeaderBar(
                state = state,
                notificationsGranted = notificationsGranted,
                onRequestAlerts = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notificationsGranted) {
                        notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        sendTestAlert()
                    }
                },
                onOpenShop = {
                    moreInitialSubTab = MoreSubTab.SHOP
                    moreNavVersion++
                    currentTab = AppTab.MORE
                },
                onOpenSettings = {
                    moreInitialSubTab = MoreSubTab.GENERAL
                    moreNavVersion++
                    currentTab = AppTab.MORE
                }
            )

            // Streak Rescue Banner if eligible
            state.brokenStreakRescueInfo?.let { info ->
                StreakRescueBanner(
                    info = info,
                    spendableXp = state.spendableXp,
                    onRescue = {
                        if (repo.rescueBrokenStreak()) Toast.makeText(ctx, "Streak rescued!", Toast.LENGTH_SHORT).show()
                        else Toast.makeText(ctx, "Need ${info.costXp} XP to rescue", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                )
            }

            // Active Tab Content (ALL 6 tabs)
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when (currentTab) {
                    AppTab.TIMER -> FocusScreen(
                        state = state,
                        timer = timer,
                        tiltX = tiltX,
                        tiltY = tiltY,
                        onScrollingChanged = { isScrolling = it },
                        onStartTimer = { mode, mins -> onStartService(mode, mins) },
                        onPauseTimer = { onServiceAction(TimerService.ACTION_PAUSE, false) },
                        onResumeTimer = { onServiceAction(TimerService.ACTION_RESUME, false) },
                        onStopTimer = { rec -> onServiceAction(TimerService.ACTION_STOP, rec) },
                        onSelectModeHint = {},
                        onSelectSubject = repo::selectSubject,
                        onAddSubject = repo::addSubject,
                        onUpdateSubject = repo::updateSubject,
                        onDeleteSubject = repo::deleteSubject,
                        onSelectTask = repo::selectTask,
                        onQuickAddTask = repo::addTaskAndSelect,
                        onOpenTasksTab = { currentTab = AppTab.TASKS },
                        onFocusMinutesChanged = repo::setLastFocusMinutes,
                        onBreakMinutesChanged = repo::setLastBreakMinutes,
                        onAutoPomodoroChanged = repo::setAutoPomodoro,
                        onToggleSound = {
                            repo.setSoundEnabled(!state.soundEnabled)
                            onServiceAction(TimerService.ACTION_UPDATE_AUDIO, false)
                        },
                        onSelectAmbient = {
                            repo.setAmbientSound(it)
                            if (timer.isRunning && state.soundEnabled) SoundEngine.startAmbient(it, state.ambientVolume)
                            onServiceAction(TimerService.ACTION_UPDATE_AUDIO, false)
                        },
                        onChangeVolume = {
                            repo.setAmbientVolume(it)
                            SoundEngine.setAmbientVolume(it)
                        },
                        onSelectChime = repo::setChimeSound,
                        onUnlockSound = { snd ->
                            if (repo.unlockShopItem("sound:${snd.id}", snd.xpPrice)) {
                                repo.setAmbientSound(snd)
                                Toast.makeText(ctx, "${snd.label} unlocked!", Toast.LENGTH_SHORT).show()
                            } else Toast.makeText(ctx, "Need ${snd.xpPrice} XP", Toast.LENGTH_SHORT).show()
                        }
                    )

                    AppTab.INSIGHTS -> InsightsScreen(
                        state = state,
                        onScrollingChanged = { isScrolling = it },
                        onBuyFreeze = {
                            val ok = repo.buyStreakFreeze()
                            Toast.makeText(ctx, if (ok) "Streak Freeze Shield added!" else "Max 3 owned or need 300 XP", Toast.LENGTH_SHORT).show()
                        },
                        onUseFreezeToday = {
                            val ok = repo.useStreakFreezeToday()
                            Toast.makeText(ctx, if (ok) "Today is protected!" else "Already frozen or none left", Toast.LENGTH_SHORT).show()
                        }
                    )

                    AppTab.TASKS -> TasksScreen(
                        state = state,
                        onScrollingChanged = { isScrolling = it },
                        onUpdateDailyGoal = { m, t -> repo.setDailyGoal(m, t) },
                        onLog15Min = {
                            repo.logQuickMinutes(15)
                            Toast.makeText(ctx, "+15m logged!", Toast.LENGTH_SHORT).show()
                        },
                        onAddTask = repo::addTask,
                        onEditTask = repo::editTask,
                        onToggleTask = repo::toggleTaskCompleted,
                        onDeleteTask = repo::deleteTask,
                        onFocusTask = { t ->
                            repo.selectTask(t.id)
                            repo.setLastFocusMinutes(t.targetMinutes)
                            currentTab = AppTab.TIMER
                        }
                    )

                    AppTab.PLAN -> PlanScreen(
                        state = state,
                        onScrollingChanged = { isScrolling = it },
                        onUpdateConfig = repo::setPlanConfig,
                        onAddPlanSubject = repo::addPlanSubject,
                        onRemovePlanSubject = repo::removePlanSubject,
                        onToggleBlockDone = repo::togglePlanBlockDone,
                        onStartPlannedBlock = { subj, hrs ->
                            val mins = (hrs * 60f).toInt().coerceIn(15, 180)
                            repo.setLastFocusMinutes(mins)
                            currentTab = AppTab.TIMER
                            Toast.makeText(ctx, "Loaded ${subj.name} (${mins}m)", Toast.LENGTH_SHORT).show()
                        },
                        onClearPlan = repo::clearPlan
                    )

                    AppTab.CALENDAR -> CalendarScreen(
                        state = state,
                        onScrollingChanged = { isScrolling = it },
                        onAddExam = repo::addExam,
                        onDeleteExam = repo::deleteExam,
                        onAddTaskOnDate = { title, mins, date -> repo.addTask(title, mins, state.activeSubjectId, date) }
                    )

                    AppTab.MORE -> MoreScreen(
                        state = state,
                        initialSubTab = moreInitialSubTab,
                        navVersion = moreNavVersion,
                        notificationsGranted = notificationsGranted,
                        onScrollingChanged = { isScrolling = it },
                        onClaimDailyQuest = { q -> if (repo.claimDailyQuest(q)) Toast.makeText(ctx, "+${q.xp} XP claimed!", Toast.LENGTH_SHORT).show() },
                        onClaimWeeklyQuest = { q -> if (repo.claimWeeklyQuest(q)) Toast.makeText(ctx, "+${q.xp} XP claimed!", Toast.LENGTH_SHORT).show() },
                        onToggleDarkMode = repo::setDarkMode,
                        onApplyLook = repo::applyCompleteLook,
                        onSelectPalette = repo::setSurfacePalette,
                        onSelectAccent = repo::setAccentTheme,
                        onSelectFont = repo::setStudyFont,
                        onSelectClock = repo::setClockStyle,
                        onSelectWallpaper = repo::setWallpaper,
                        onSelectAmbient = repo::setAmbientSound,
                        onChangeVolume = { v -> repo.setAmbientVolume(v); SoundEngine.setAmbientVolume(v) },
                        onSelectBuddySkin = repo::setBuddySkin,
                        onToggleBuddy = repo::setBuddyEnabled,
                        onUnlockItem = { k, c -> repo.unlockShopItem(k, c) },
                        onRedeemCode = repo::redeemCode,
                        onWatchAdForXp = {
                            AdMobManager.showRewarded(
                                activity = activity,
                                onEarned = {
                                    repo.grantAdRewardXp(50)
                                    Toast.makeText(ctx, "+50 XP earned!", Toast.LENGTH_SHORT).show()
                                },
                                onUnavailable = {
                                    Toast.makeText(ctx, "Ad loading — try again in a moment", Toast.LENGTH_SHORT).show()
                                }
                            )
                        },
                        onAddReminder = repo::addReminder,
                        onToggleReminder = repo::toggleReminder,
                        onDeleteReminder = repo::deleteReminder,
                        onTestAlert = { sendTestAlert() },
                        onRequestAlerts = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        },
                        onSelectLanguage = { repo.selectLanguage(it, markPicked = true) },
                        onToggle24Hour = repo::setUse24HourTime,
                        onToggleNotifications = repo::setNotificationsEnabled,
                        onToggleChime = repo::setSoundEnabled,
                        onSelectChime = repo::setChimeSound,
                        onToggleClockTilt = repo::setClockTiltEnabled,
                        onToggleAutoPomodoro = repo::setAutoPomodoro,
                        onSetBreakMinutes = repo::setLastBreakMinutes,
                        onSetDailyGoalMinutes = { repo.setDailyGoal(it) },
                        onExportJson = repo::exportJson,
                        onImportJson = repo::importJson,
                        onResetAllData = repo::resetAllData,
                        onOpenGuide = { showBreakCoachDialog = true }
                    )
                }
            }

            // 6-Tab Bottom Navigation Dock (Timer, Insights, Tasks, Plan, Calendar, More)
            BottomDockBar(
                current = currentTab,
                onSelect = { tab ->
                    if (tab == AppTab.MORE && currentTab != AppTab.MORE) {
                        moreInitialSubTab = MoreSubTab.REWARDS
                        moreNavVersion++
                    }
                    currentTab = tab
                }
            )

            // Native AdMob adaptive banner strictly BELOW the dock (zero overlap)
            AdMobBannerBar(
                modifier = Modifier.fillMaxWidth(),
                containerColor = p.dockBg
            )
        }

        // Floating Draggable Study Buddy with edge snapping & scroll fade
        if (state.languagePicked && state.onboardingCompleted && !timer.isRunning && !timer.isPaused) {
            StudyBuddyOverlay(
                state = state,
                mood = buddyMood,
                isScrolling = isScrolling,
                onSavePosition = repo::saveBuddyPosition,
                onTriggerBreakCoach = { showBreakCoachDialog = true }
            )
        }

        // First-Run Language Picker -> 3-Frame Animated Onboarding
        if (!state.languagePicked) {
            LanguagePickerOverlay(
                selected = state.language,
                onPick = { repo.selectLanguage(it, markPicked = true) }
            )
        } else if (!state.onboardingCompleted) {
            OnboardingOverlay(
                initialGoalMinutes = state.dailyGoalMinutes,
                todayIso = state.todayIso,
                onComplete = { gMin, exTitle, exDate, exImp ->
                    repo.completeOnboarding(gMin, exTitle, exDate, exImp)
                }
            )
        }
    }

    if (showCompleteSheet) {
        SessionCompleteSheet(
            minutes = timer.lastCompletedMinutes.coerceAtLeast(1),
            mode = timer.lastCompletedMode,
            streak = state.currentStreak,
            todayMinutes = state.todayMinutes,
            onDismiss = { showCompleteSheet = false },
            onStartAnother = {
                showCompleteSheet = false
                currentTab = AppTab.TIMER
            }
        )
    }

    if (showBreakCoachDialog) {
        BreakPostureDialog(
            onStartBreak = {
                currentTab = AppTab.TIMER
                onStartService(TimerMode.BREAK, state.lastBreakMinutes)
            },
            onDismiss = { showBreakCoachDialog = false }
        )
    }
}

private data class DockEntry(val tab: AppTab, val icon: ImageVector)

@Composable
private fun BottomDockBar(
    current: AppTab,
    onSelect: (AppTab) -> Unit
) {
    val p = LocalStudyPalette.current
    val items = remember {
        listOf(
            DockEntry(AppTab.TIMER, Icons.Rounded.Timer),
            DockEntry(AppTab.INSIGHTS, Icons.Rounded.ShowChart),
            DockEntry(AppTab.TASKS, Icons.Rounded.CheckBox),
            DockEntry(AppTab.PLAN, Icons.Rounded.EventNote),
            DockEntry(AppTab.CALENDAR, Icons.Rounded.CalendarMonth),
            DockEntry(AppTab.MORE, Icons.Rounded.Settings)
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(p.dockBg)
            .border(1.dp, p.border, RoundedCornerShape(24.dp))
            .padding(horizontal = 4.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        items.forEach { entry ->
            val sel = current == entry.tab
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        if (sel) Brush.verticalGradient(listOf(p.accent.copy(alpha = 0.24f), p.accent2.copy(alpha = 0.14f)))
                        else Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                    )
                    .clickable { onSelect(entry.tab) }
                    .padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Icon(
                    imageVector = entry.icon,
                    contentDescription = entry.tab.label,
                    tint = if (sel) p.accent else p.textMuted,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = entry.tab.label,
                    fontSize = 9.5.sp,
                    fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                    color = if (sel) p.accent else p.textMuted,
                    maxLines = 1
                )
            }
        }
    }
}
