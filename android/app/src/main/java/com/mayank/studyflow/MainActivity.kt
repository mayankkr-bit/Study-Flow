package com.mayank.studyflow

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import android.view.animation.DecelerateInterpolator
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import com.mayank.studyflow.ads.AdMobBannerBar
import com.mayank.studyflow.ads.AdMobManager
import com.mayank.studyflow.analytics.StudyFlowAnalytics
import com.mayank.studyflow.data.AmbientSound
import com.mayank.studyflow.data.AppTab
import com.mayank.studyflow.data.ChimeSound
import com.mayank.studyflow.data.TimerMode
import com.mayank.studyflow.service.TimerService
import com.mayank.studyflow.service.TimerStateHolder
import com.mayank.studyflow.ui.components.FloatingStudyBuddyOverlay
import com.mayank.studyflow.ui.components.StudyBuddyGuideModal
import com.mayank.studyflow.ui.screens.CalendarScreen
import com.mayank.studyflow.ui.screens.FocusScreen
import com.mayank.studyflow.ui.screens.InsightsScreen
import com.mayank.studyflow.ui.screens.MoreScreen
import com.mayank.studyflow.ui.screens.PlanScreen
import com.mayank.studyflow.ui.screens.TasksScreen
import com.mayank.studyflow.ui.theme.AuroraPeaksBackground
import com.mayank.studyflow.ui.theme.LocalStudyFlowColors
import com.mayank.studyflow.ui.theme.StudyFlowTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val notificationPermLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ -> }

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.parseColor("#0B0B0F"))
        )

        // Smooth fade-out transition from matte black #0B0B0F splash into StudyFlow
        splashScreen.setOnExitAnimationListener { provider ->
            try {
                provider.view.animate()
                    .alpha(0f)
                    .setDuration(260L)
                    .setInterpolator(DecelerateInterpolator())
                    .withEndAction {
                        try { provider.remove() } catch (_: Exception) {}
                    }
                    .start()
            } catch (_: Exception) {
                try { provider.remove() } catch (_: Exception) {}
            }
        }

        // Init AdMob safely off the critical first-frame draw
        window.decorView.postDelayed({ AdMobManager.initialize(this) }, 450L)

        // Request POST_NOTIFICATIONS on Android 13+ so background timer & chimes show reliably
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                window.decorView.postDelayed({
                    try {
                        notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } catch (_: Exception) {}
                }, 1400L)
            }
        }

        val repo = (application as StudyFlowApp).repository

        setContent {
            val state by repo.state.collectAsState()
            val timer by TimerStateHolder.timer.collectAsState()
            val snackbarHostState = remember { SnackbarHostState() }
            val scope = rememberCoroutineScope()

            var currentTab by remember { mutableStateOf(AppTab.TIMER) }
            var selectedMode by remember { mutableStateOf(TimerMode.FOCUS) }
            var draftMinutes by remember { mutableIntStateOf(state.defaultFocusMinutes) }
            var lastSeenCompleted by remember { mutableLongStateOf(0L) }
            var buddyHappy by remember { mutableStateOf(false) }
            var showGuide by remember { mutableStateOf(false) }

            // Sync system bar icon contrast with Light / Dark mode
            LaunchedEffect(state.lightMode) {
                try {
                    val ctrl = WindowCompat.getInsetsController(window, window.decorView)
                    ctrl.isAppearanceLightStatusBars = state.lightMode
                    ctrl.isAppearanceLightNavigationBars = state.lightMode
                } catch (_: Exception) {}
            }

            // Show first-launch Study Buddy All-Features Guide once
            LaunchedEffect(state.guideCompleted) {
                if (!state.guideCompleted) {
                    delay(450L)
                    showGuide = true
                }
            }

            // Celebrate session completion + optional Auto-Pomodoro transition
            LaunchedEffect(timer.sessionCompletedTrigger) {
                if (timer.sessionCompletedTrigger > 0L && timer.sessionCompletedTrigger != lastSeenCompleted) {
                    lastSeenCompleted = timer.sessionCompletedTrigger
                    buddyHappy = true
                    StudyFlowAnalytics.logEvent(
                        "session_complete",
                        mapOf("minutes" to timer.lastCompletedMinutes, "mode" to timer.lastCompletedMode.name)
                    )
                    val msg = if (timer.lastCompletedMode == TimerMode.BREAK) {
                        "Break done! Ready to focus again."
                    } else {
                        "Session complete! +${timer.lastCompletedMinutes * 2 + 15} XP"
                    }
                    scope.launch { snackbarHostState.showSnackbar(msg) }

                    if (state.autoPomodoro) {
                        val nextMode = if (timer.lastCompletedMode == TimerMode.BREAK) TimerMode.FOCUS else TimerMode.BREAK
                        selectedMode = nextMode
                        draftMinutes = if (nextMode == TimerMode.BREAK) state.defaultBreakMinutes else state.defaultFocusMinutes
                    }
                    delay(6000L)
                    buddyHappy = false
                }
            }

            val sendServiceAction: (String, Intent.() -> Unit) -> Unit = { action, configure ->
                val intent = Intent(this@MainActivity, TimerService::class.java).apply {
                    this.action = action
                    configure()
                }
                try {
                    if (action == TimerService.ACTION_START && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        ContextCompat.startForegroundService(this@MainActivity, intent)
                    } else {
                        startService(intent)
                    }
                } catch (_: Exception) {
                }
            }

            StudyFlowTheme(palette = state.themePalette, lightMode = state.lightMode) {
                val colors = LocalStudyFlowColors.current

                Box(modifier = Modifier.fillMaxSize()) {
                    // Flowing Midnight Aurora (Aurora Peaks) edge-to-edge background
                    AuroraPeaksBackground()

                    Scaffold(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding(),
                        containerColor = Color.Transparent,
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        bottomBar = {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(if (colors.isLight) Color(0xEEF8FAFC) else Color(0xEB070B14))
                                    .navigationBarsPadding()
                            ) {
                                StudyFlowBottomDock(
                                    currentTab = currentTab,
                                    onSelectTab = {
                                        currentTab = it
                                        StudyFlowAnalytics.logEvent("tab_view", mapOf("tab" to it.label))
                                    }
                                )
                                // Non-overlapping bottom adaptive banner placed structurally BELOW the dock
                                AdMobBannerBar(
                                    containerColor = if (colors.isLight) Color(0xFFF1F5F9) else Color(0xFF070B14)
                                )
                            }
                        }
                    ) { innerPadding ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                            Crossfade(
                                targetState = currentTab,
                                animationSpec = tween(160),
                                label = "tabCrossfade"
                            ) { tab ->
                                when (tab) {
                                    AppTab.TIMER -> FocusScreen(
                                        state = state,
                                        timer = timer,
                                        selectedMode = selectedMode,
                                        draftMinutes = draftMinutes,
                                        onModeSelected = { mode ->
                                            selectedMode = mode
                                            draftMinutes = when (mode) {
                                                TimerMode.FOCUS -> state.defaultFocusMinutes
                                                TimerMode.BREAK -> state.defaultBreakMinutes
                                                TimerMode.TIMER -> 10
                                            }
                                        },
                                        onMinutesChanged = { m ->
                                            draftMinutes = m.coerceIn(selectedMode.minMinutes, selectedMode.maxMinutes)
                                        },
                                        onSelectSubject = { subId ->
                                            repo.update { it.copy(selectedSubjectId = subId) }
                                        },
                                        onAddSubject = { name, hex ->
                                            repo.addSubject(name, hex)
                                        },
                                        onRenameSubject = { id, newName, hex ->
                                            repo.renameSubject(id, newName, hex)
                                        },
                                        onDeleteSubject = { id ->
                                            repo.deleteSubject(id)
                                        },
                                        onSelectTask = { taskId ->
                                            repo.update { it.copy(selectedTaskId = taskId) }
                                        },
                                        onManageTasksClick = {
                                            currentTab = AppTab.TASKS
                                        },
                                        onToggleAutoPomodoro = { enabled ->
                                            repo.update { it.copy(autoPomodoro = enabled) }
                                        },
                                        onChangeDefaultBreak = { mins ->
                                            repo.update { it.copy(defaultBreakMinutes = mins.coerceIn(1, 60)) }
                                        },
                                        onStart = {
                                            val task = state.tasks.firstOrNull { it.id == state.selectedTaskId }
                                            sendServiceAction(TimerService.ACTION_START) {
                                                putExtra(TimerService.EXTRA_MODE, selectedMode.name)
                                                putExtra(TimerService.EXTRA_TOTAL_SECONDS, draftMinutes * 60)
                                                putExtra(TimerService.EXTRA_AMBIENT, state.ambientSound.id)
                                                putExtra(TimerService.EXTRA_CHIME, state.chimeSound.id)
                                                putExtra(TimerService.EXTRA_SOUND_ENABLED, state.soundEnabled)
                                                putExtra(TimerService.EXTRA_TASK_ID, task?.id)
                                                putExtra(TimerService.EXTRA_SUBJECT_ID, state.selectedSubjectId ?: task?.subjectId)
                                            }
                                            StudyFlowAnalytics.logEvent(
                                                "timer_start",
                                                mapOf("mode" to selectedMode.name, "minutes" to draftMinutes)
                                            )
                                        },
                                        onPause = { sendServiceAction(TimerService.ACTION_PAUSE) {} },
                                        onResume = { sendServiceAction(TimerService.ACTION_RESUME) {} },
                                        onEnd = { record ->
                                            sendServiceAction(TimerService.ACTION_STOP) {
                                                putExtra(TimerService.EXTRA_RECORD, record)
                                            }
                                        },
                                        onToggleSound = {
                                            val next = !state.soundEnabled
                                            repo.update { it.copy(soundEnabled = next) }
                                            sendServiceAction(TimerService.ACTION_UPDATE_AUDIO) {
                                                putExtra(TimerService.EXTRA_AMBIENT, state.ambientSound.id)
                                                putExtra(TimerService.EXTRA_CHIME, state.chimeSound.id)
                                                putExtra(TimerService.EXTRA_SOUND_ENABLED, next)
                                            }
                                        },
                                        onPickAmbient = { amb: AmbientSound ->
                                            repo.update { it.copy(ambientSound = amb) }
                                            sendServiceAction(TimerService.ACTION_UPDATE_AUDIO) {
                                                putExtra(TimerService.EXTRA_AMBIENT, amb.id)
                                                putExtra(TimerService.EXTRA_CHIME, state.chimeSound.id)
                                                putExtra(TimerService.EXTRA_SOUND_ENABLED, state.soundEnabled)
                                            }
                                        },
                                        onPickChime = { ch: ChimeSound ->
                                            repo.update { it.copy(chimeSound = ch) }
                                            sendServiceAction(TimerService.ACTION_UPDATE_AUDIO) {
                                                putExtra(TimerService.EXTRA_AMBIENT, state.ambientSound.id)
                                                putExtra(TimerService.EXTRA_CHIME, ch.id)
                                                putExtra(TimerService.EXTRA_SOUND_ENABLED, state.soundEnabled)
                                            }
                                        }
                                    )

                                    AppTab.INSIGHTS -> InsightsScreen(state = state)

                                    AppTab.TASKS -> TasksScreen(
                                        state = state,
                                        onAddTask = { title, subId, mins, pri ->
                                            repo.addTask(title, subId, mins, pri)
                                        },
                                        onEditTask = { id, title, subId, mins, pri ->
                                            repo.editTask(id, title, subId, mins, pri)
                                        },
                                        onToggleTask = { id -> repo.toggleTask(id) },
                                        onDeleteTask = { id -> repo.deleteTask(id) },
                                        onFocusTask = { id, subId, mins ->
                                            repo.update { it.copy(selectedTaskId = id, selectedSubjectId = subId ?: it.selectedSubjectId) }
                                            selectedMode = TimerMode.FOCUS
                                            draftMinutes = mins.coerceIn(1, 180)
                                            currentTab = AppTab.TIMER
                                        }
                                    )

                                    AppTab.PLAN -> PlanScreen(
                                        state = state,
                                        onStartBlock = { subId, taskId, mins ->
                                            repo.update { it.copy(selectedSubjectId = subId, selectedTaskId = taskId) }
                                            selectedMode = TimerMode.FOCUS
                                            draftMinutes = mins.coerceIn(1, 180)
                                            currentTab = AppTab.TIMER
                                        },
                                        onChangeDailyGoal = { goal ->
                                            repo.update { it.copy(dailyGoalMinutes = goal) }
                                        },
                                        onGoToCalendar = { currentTab = AppTab.CALENDAR },
                                        onGoToTasks = { currentTab = AppTab.TASKS }
                                    )

                                    AppTab.CALENDAR -> CalendarScreen(
                                        state = state,
                                        onAddExam = { title, subId, date -> repo.addExam(title, subId, date) },
                                        onEditExam = { id, title, subId, date -> repo.editExam(id, title, subId, date) },
                                        onDeleteExam = { id -> repo.deleteExam(id) }
                                    )

                                    AppTab.MORE -> MoreScreen(
                                        state = state,
                                        onSelectTheme = { theme ->
                                            val key = "theme_${theme.id}"
                                            if (state.hasUnlocked(key, theme.xpCost) || repo.unlockWithXp(key, theme.xpCost)) {
                                                repo.update { it.copy(themePalette = theme) }
                                            } else {
                                                scope.launch { snackbarHostState.showSnackbar("Need ${theme.xpCost} XP — tap +100 XP or finish a session!") }
                                            }
                                        },
                                        onToggleLightMode = { light -> repo.update { it.copy(lightMode = light) } },
                                        onSelectClock = { style ->
                                            val key = "clock_${style.id}"
                                            if (state.hasUnlocked(key, style.xpCost) || repo.unlockWithXp(key, style.xpCost)) {
                                                repo.update { it.copy(clockStyle = style) }
                                            } else {
                                                scope.launch { snackbarHostState.showSnackbar("Need ${style.xpCost} XP to unlock ${style.label}.") }
                                            }
                                        },
                                        onSelectClockFont = { font ->
                                            repo.update { it.copy(clockFont = font) }
                                        },
                                        onSelectSkin = { skin ->
                                            val key = "skin_${skin.id}"
                                            if (state.hasUnlocked(key, skin.xpCost) || repo.unlockWithXp(key, skin.xpCost)) {
                                                repo.update { it.copy(buddySkin = skin) }
                                            } else {
                                                scope.launch { snackbarHostState.showSnackbar("Need ${skin.xpCost} XP to unlock ${skin.label}.") }
                                            }
                                        },
                                        onSelectAccessory = { acc ->
                                            val key = "acc_${acc.id}"
                                            if (state.hasUnlocked(key, acc.xpCost) || repo.unlockWithXp(key, acc.xpCost)) {
                                                repo.update { it.copy(buddyAccessory = acc) }
                                            } else {
                                                scope.launch { snackbarHostState.showSnackbar("Need ${acc.xpCost} XP to unlock ${acc.label}.") }
                                            }
                                        },
                                        onToggleBuddy = { vis -> repo.update { it.copy(buddyVisible = vis) } },
                                        onToggleNotifications = { enabled ->
                                            repo.update { it.copy(notificationsEnabled = enabled) }
                                        },
                                        onSelectLanguage = { lang ->
                                            repo.update { it.copy(language = lang) }
                                            scope.launch { snackbarHostState.showSnackbar("Language set to ${lang.label}.") }
                                        },
                                        onPickAmbient = { amb ->
                                            repo.update { it.copy(ambientSound = amb) }
                                            sendServiceAction(TimerService.ACTION_UPDATE_AUDIO) {
                                                putExtra(TimerService.EXTRA_AMBIENT, amb.id)
                                                putExtra(TimerService.EXTRA_CHIME, state.chimeSound.id)
                                                putExtra(TimerService.EXTRA_SOUND_ENABLED, state.soundEnabled)
                                            }
                                        },
                                        onPickChime = { ch ->
                                            repo.update { it.copy(chimeSound = ch) }
                                            sendServiceAction(TimerService.ACTION_UPDATE_AUDIO) {
                                                putExtra(TimerService.EXTRA_AMBIENT, state.ambientSound.id)
                                                putExtra(TimerService.EXTRA_CHIME, ch.id)
                                                putExtra(TimerService.EXTRA_SOUND_ENABLED, state.soundEnabled)
                                            }
                                        },
                                        onChangeDailyGoal = { goal -> repo.update { it.copy(dailyGoalMinutes = goal) } },
                                        onBuyStreakFreeze = {
                                            if (repo.buyStreakFreeze(200)) {
                                                scope.launch { snackbarHostState.showSnackbar("Streak Freeze added!") }
                                            } else {
                                                scope.launch { snackbarHostState.showSnackbar("Need 200 XP for a Streak Freeze.") }
                                            }
                                        },
                                        onWatchRewardedXp = {
                                            AdMobManager.showRewarded(
                                                activity = this@MainActivity,
                                                onEarned = {
                                                    repo.update { it.copy(xp = it.xp + 100) }
                                                    StudyFlowAnalytics.logEvent("rewarded_ad_earned", mapOf("xp" to 100))
                                                    scope.launch { snackbarHostState.showSnackbar("+100 XP earned! Thanks for supporting StudyFlow.") }
                                                },
                                                onUnavailable = {
                                                    scope.launch { snackbarHostState.showSnackbar("Ad loading — please try again in a moment.") }
                                                }
                                            )
                                        },
                                        onExportBackup = { repo.exportJson() },
                                        onImportBackup = { raw -> repo.importJson(raw) },
                                        onNotify = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
                                        onReplayGuide = { showGuide = true }
                                    )
                                }
                            }

                            // Floating Draggable StudyFlow Robot Buddy
                            FloatingStudyBuddyOverlay(
                                state = state,
                                mode = if (timer.isRunning || timer.isPaused) timer.mode else selectedMode,
                                isRunning = timer.isRunning,
                                isPaused = timer.isPaused,
                                justCompleted = buddyHappy,
                                onPositionChanged = { x, y ->
                                    repo.update { it.copy(buddyXFraction = x, buddyYFraction = y) }
                                }
                            )
                        }
                    }

                    if (showGuide) {
                        StudyBuddyGuideModal(
                            onDismiss = {
                                showGuide = false
                                repo.update { it.copy(guideCompleted = true) }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StudyFlowBottomDock(
    currentTab: AppTab,
    onSelectTab: (AppTab) -> Unit
) {
    val colors = LocalStudyFlowColors.current
    // Exact original 6-tab order: Timer, Insights, Tasks, Plan, Calendar, More
    val items: List<Triple<AppTab, ImageVector, String>> = listOf(
        Triple(AppTab.TIMER, Icons.Rounded.Timer, "Timer"),
        Triple(AppTab.INSIGHTS, Icons.Rounded.TrendingUp, "Insights"),
        Triple(AppTab.TASKS, Icons.Rounded.CheckBox, "Tasks"),
        Triple(AppTab.PLAN, Icons.Rounded.EventNote, "Plan"),
        Triple(AppTab.CALENDAR, Icons.Rounded.CalendarMonth, "Calendar"),
        Triple(AppTab.MORE, Icons.Rounded.Tune, "More")
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(colors.surface)
            .border(1.dp, colors.border, RoundedCornerShape(18.dp))
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        items.forEach { (tab, icon, label) ->
            val active = currentTab == tab
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        if (active) Brush.linearGradient(listOf(colors.accent, colors.accentSecondary))
                        else Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
                    )
                    .clickable { onSelectTab(tab) }
                    .padding(vertical = 7.dp, horizontal = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (active) Color.White else colors.textMuted,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = label,
                    color = if (active) Color.White else colors.textMuted,
                    fontSize = 9.5.sp,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Clip
                )
            }
        }
    }
}
