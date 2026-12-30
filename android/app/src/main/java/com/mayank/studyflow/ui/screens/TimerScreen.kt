package com.mayank.studyflow.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.delay
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mayank.studyflow.data.AmbientSound
import com.mayank.studyflow.data.ChimeTone
import com.mayank.studyflow.data.ClockFont
import com.mayank.studyflow.data.ClockStyle
import com.mayank.studyflow.data.FocusTaskOption
import com.mayank.studyflow.data.PlannerTarget
import com.mayank.studyflow.data.StudyFlowUiState
import com.mayank.studyflow.data.StudySubject
import com.mayank.studyflow.data.TimerMode
import com.mayank.studyflow.ui.components.ClockStyleMiniPreview
import com.mayank.studyflow.ui.components.InteractiveTimerDial
import com.mayank.studyflow.ui.components.PomodoroDotsRow
import com.mayank.studyflow.ui.components.SoundAndChimeSheet
import com.mayank.studyflow.ui.theme.GlassCard
import com.mayank.studyflow.ui.theme.GradientPillButton
import com.mayank.studyflow.ui.theme.LocalAnimationsActive
import com.mayank.studyflow.ui.theme.LocalAppStrings
import com.mayank.studyflow.ui.theme.LocalHapticsHelper
import com.mayank.studyflow.ui.theme.PersonalizationCatalog
import com.mayank.studyflow.ui.theme.StudyFlowTheme
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import com.mayank.studyflow.data.EnergyLevel
import com.mayank.studyflow.data.TaskPriority
import com.mayank.studyflow.ui.theme.toClockTextStyle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Complete pure Kotlin + Jetpack Compose Timer screen matching the original StudyFlow web app.
 * Zero `Modifier.blur()`, GPU `graphicsLayer` sliding indicators, generous bottom padding
 * so the floating Study Buddy never overlaps the Auto-Pomodoro card.
 */
@Composable
fun TimerScreen(
    state: StudyFlowUiState,
    onSelectMode: (TimerMode) -> Unit,
    onDialDurationChange: (Int, Boolean) -> Unit,
    onSetFocusPreset: (Int) -> Unit,
    onSetBreakDuration: (Int) -> Unit,
    onStartOrResume: () -> Unit,
    onPause: () -> Unit,
    onReset: () -> Unit,
    onFinishCountUp: () -> Unit,
    onEnterFullscreen: () -> Unit,
    onSelectSubject: (String?) -> Unit,
    onAddSubject: (String, Long) -> Unit,
    onDeleteSubject: (String) -> Unit,
    onSelectTask: (FocusTaskOption?) -> Unit,
    onAddQuickTask: (String, Int, String?) -> Unit,
    onNavigateToTasks: () -> Unit,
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
    onToggleTaskCompleted: (String) -> Int = { 0 },
    onSelectEnergyLevel: (EnergyLevel) -> Unit = {},
    onToggleStrictMode: (Boolean) -> Unit = {},
    onToggleExamWeekMode: (Boolean) -> Unit = {},
    onPinExam: (String?) -> Unit = {},
    onTakeSmartBreak5m: () -> Unit = {},
    onSetAnchorTask: (String?, String?, Boolean) -> Unit = { _, _, _ -> },
    onToggleAnchorTaskCompleted: () -> Unit = {},
    onUnlockCustomization: (String, String, Int) -> String,
    onOpenSpecialThemeDetail: () -> Unit = {},
    onOpenStudyRooms: () -> Unit = {},
    onToggleFloatingBuddy: () -> Unit = {},
    onShowToast: (String) -> Unit
) {
    val colors = StudyFlowTheme.colors
    val strings = LocalAppStrings.current
    val haptics = LocalHapticsHelper.current
    val timer = state.timer

    val selectedSubject by remember(state.subjects, timer.selectedSubjectId) {
        derivedStateOf { state.subjects.firstOrNull { it.id == timer.selectedSubjectId } }
    }
    val selectedSubjectColor = selectedSubject?.let { Color(it.colorHex) }

    var addSubjectOpen by remember { mutableStateOf(false) }
    var styleSheetOpen by remember { mutableStateOf(false) }
    var audioSheetOpen by remember { mutableStateOf(false) }
    var taskPickerOpen by remember { mutableStateOf(false) }
    var strictInfoOpen by remember { mutableStateOf(false) }
    var examSheetOpen by remember { mutableStateOf(false) }
    var anchorSheetOpen by remember { mutableStateOf(false) }
    var timerModeSheetOpen by remember { mutableStateOf(false) }
    var lastExtendTapMs by remember { mutableLongStateOf(0L) }
    var breakNudgeDismissed by remember(timer.focusDurationMinutes, timer.mode) { mutableStateOf(false) }
    val selectedTaskObj = remember(state.tasks, timer.selectedTaskId) {
        timer.selectedTaskId?.let { id -> state.tasks.firstOrNull { it.id == id } }
    }

    val upcomingExams = remember(state.planner.targets) {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val now = Date()
        state.planner.targets.mapNotNull { t ->
            val d = runCatching { fmt.parse(t.examDateKey) }.getOrNull() ?: return@mapNotNull null
            val days = ((d.time - now.time) / 86_400_000L).toInt()
            if (days >= 0) t to days else null
        }.sortedBy { it.second }
    }
    val pinnedExamInfo = remember(upcomingExams, state.personalization.pinnedExamId) {
        val pinId = state.personalization.pinnedExamId
        (if (!pinId.isNullOrBlank()) upcomingExams.firstOrNull { it.first.id == pinId } else null)
            ?: upcomingExams.firstOrNull()
    }
    val examWeekActive = state.personalization.examWeekMinimalMode

    val timerElapsedSeconds = when (timer.mode) {
        TimerMode.COUNT_UP -> timer.elapsedSeconds.coerceAtLeast(0)
        TimerMode.FOCUS -> ((timer.focusDurationMinutes * 60) - timer.remainingSeconds).coerceAtLeast(0)
        TimerMode.BREAK -> ((timer.breakDurationMinutes * 60) - timer.remainingSeconds).coerceAtLeast(0)
    }
    val showSmartBreakNudge = timer.isRunning &&
        timer.mode != TimerMode.BREAK &&
        timerElapsedSeconds >= 50 * 60 &&
        !breakNudgeDismissed
    LaunchedEffect(timerElapsedSeconds < 60) {
        if (timerElapsedSeconds < 60) breakNudgeDismissed = false
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 168.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Non-intrusive StudyBuddy Smart Break nudge after 50+ continuous focus minutes
            AnimatedVisibility(
                visible = showSmartBreakNudge,
                enter = fadeIn(tween(240, easing = FastOutSlowInEasing)),
                exit = fadeOut(tween(180, easing = FastOutSlowInEasing))
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = colors.accentStart.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, colors.accentStart.copy(alpha = 0.40f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(colors.accentStart.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Coffee,
                                    contentDescription = null,
                                    tint = colors.accentStart,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "StudyBuddy · ${timerElapsedSeconds / 60}m deep focus",
                                    color = colors.textPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Ready for a quick 5-minute stretch & water break?",
                                    color = colors.textSecondary,
                                    fontSize = 10.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = colors.accentStart,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(50))
                                    .clickable {
                                        haptics.confirm()
                                        breakNudgeDismissed = true
                                        onTakeSmartBreak5m()
                                    }
                            ) {
                                Text(
                                    text = "Take 5m Break",
                                    color = Color.White,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    modifier = Modifier.padding(vertical = 7.dp)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = colors.pillBg,
                                border = BorderStroke(1.dp, colors.cardBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(50))
                                    .clickable {
                                        haptics.tick()
                                        breakNudgeDismissed = true
                                    }
                            ) {
                                Text(
                                    text = "Keep Going",
                                    color = colors.textPrimary,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    modifier = Modifier.padding(vertical = 7.dp)
                                )
                            }
                        }
                    }
                }
            }

            // EXAM-WEEK MINIMAL MODE (razor-clean distraction-free view when toggled ON)
            if (examWeekActive) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = colors.accentStart.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, colors.accentStart.copy(alpha = 0.38f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .clickable {
                            haptics.tick()
                            examSheetOpen = true
                        }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Event,
                                contentDescription = null,
                                tint = colors.accentStart,
                                modifier = Modifier.size(18.dp)
                            )
                            Column {
                                Text(
                                    text = strings.examWeekModeTitle,
                                    color = colors.accentStart,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = pinnedExamInfo?.let { (exam, days) ->
                                        val dLabel = if (days == 1) "1 day left" else "$days days left"
                                        "${exam.name} · $dLabel"
                                    } ?: strings.examWeekNoExamSub,
                                    color = colors.textPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = colors.pillBg,
                            border = BorderStroke(1.dp, colors.cardBorder),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable {
                                    haptics.tick()
                                    onToggleExamWeekMode(false)
                                }
                        ) {
                            Text(
                                text = strings.examWeekExitBtn,
                                color = colors.textPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                InteractiveTimerDial(
                    timer = timer,
                    subjectName = selectedSubject?.name,
                    subjectColor = selectedSubjectColor,
                    onDragDurationChange = onDialDurationChange,
                    dialSize = 278.dp,
                    isFullscreen = false
                )

                // 1-tap 45/10 Sprint button
                GradientPillButton(
                    onClick = {
                        haptics.confirm()
                        onSelectMode(TimerMode.FOCUS)
                        onSetFocusPreset(45)
                        onSetBreakDuration(10)
                        onStartOrResume()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = strings.examWeekStartSprintBtn,
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                // High-Priority pending tasks only
                val highPriority = state.tasks.filter { !it.completed && it.priority == TaskPriority.HIGH }.take(5)
                if (highPriority.isNotEmpty()) {
                    GlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = strings.examWeekHighPriority,
                                color = colors.textSecondary,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                            highPriority.forEach { task ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = colors.pillBg,
                                    border = BorderStroke(1.dp, colors.cardBorder),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            haptics.tick()
                                            onSelectTask(task)
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = task.title,
                                            color = colors.textPrimary,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "${task.durationMinutes}${strings.commonMinShort}",
                                            color = colors.accentStart,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
            // Sleek minimal Pinned Exam Countdown Pill (always accessible at top of Timer)
            Surface(
                shape = RoundedCornerShape(50),
                color = if (pinnedExamInfo != null) colors.accentStart.copy(alpha = 0.11f) else colors.pillBg,
                border = BorderStroke(
                    1.dp,
                    if (pinnedExamInfo != null) colors.accentStart.copy(alpha = 0.34f) else colors.cardBorder
                ),
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable {
                        haptics.tick()
                        examSheetOpen = true
                    }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Event,
                        contentDescription = null,
                        tint = if (pinnedExamInfo != null) colors.accentStart else colors.textSecondary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = pinnedExamInfo?.let { (exam, days) ->
                            val dLabel = if (days == 0) "Today" else if (days == 1) "1 day left" else "$days days left"
                            "${exam.name} · $dLabel"
                        } ?: "Pin exam countdown",
                        color = if (pinnedExamInfo != null) colors.textPrimary else colors.textSecondary,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = colors.accentStart.copy(alpha = 0.72f),
                        modifier = Modifier.size(13.dp)
                    )
                }
            }

            // Live Students Focusing pill (real cloud + deterministic companions, tappable for Study Rooms) + quick StudyBuddy toggle
            var companionClockMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
            LaunchedEffect(Unit) {
                while (true) {
                    delay(15_000L)
                    companionClockMs = System.currentTimeMillis()
                }
            }
            val liveCount = remember(state.livePresence.focusingNowCount, companionClockMs / 15_000L) {
                com.mayank.studyflow.data.AmbientCompanionsEngine.globalFocusingCount(
                    realCloudCount = state.livePresence.focusingNowCount,
                    utcNowMs = companionClockMs
                )
            }
            val liveDotPulse = if (LocalAnimationsActive.current) {
                val inf = rememberInfiniteTransition(label = "liveDot")
                inf.animateFloat(
                    initialValue = 0.45f,
                    targetValue = 1f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 1_100, easing = FastOutSlowInEasing),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "liveDotAlpha"
                ).value
            } else {
                1f
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xFF10B981).copy(alpha = if (colors.isDark) 0.14f else 0.10f),
                    border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.36f)),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable {
                            haptics.tick()
                            onOpenStudyRooms()
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .graphicsLayer { alpha = liveDotPulse }
                                .clip(CircleShape)
                                .background(Color(0xFF10B981))
                        )
                        Text(
                            text = if (state.livePresence.isLiveFromCloud) {
                                "$liveCount focusing right now"
                            } else {
                                "$liveCount focusing right now"
                            },
                            color = if (colors.isDark) Color(0xFFA7F3D0) else Color(0xFF047857),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = colors.pillBg,
                    border = BorderStroke(1.dp, colors.cardBorder),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable {
                            haptics.tick()
                            onToggleFloatingBuddy()
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SmartToy,
                            contentDescription = "Floating StudyBuddy",
                            tint = colors.accentStart,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "Buddy",
                            color = colors.textPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            // 1. Top Stats Strip (3 clean glass cards)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TimerStatCard(
                    icon = Icons.Rounded.Schedule,
                    label = strings.timerStatToday,
                    value = state.formattedTodayShort,
                    accent = colors.accentStart,
                    modifier = Modifier.weight(1f)
                )
                TimerStatCard(
                    icon = Icons.Rounded.TrendingUp,
                    label = strings.timerStatSessions,
                    value = state.sessionsToday.toString(),
                    accent = colors.accentEnd,
                    modifier = Modifier.weight(1f)
                )
                TimerStatCard(
                    icon = Icons.Rounded.Flag,
                    label = strings.timerStatGoal,
                    value = "${state.dailyGoalPercent}%",
                    accent = colors.success,
                    modifier = Modifier.weight(1f)
                )
            }

            // 2. Mode Switcher Pill (GPU graphicsLayer sliding active pill)
            ModeSwitcherPill(
                activeMode = timer.mode,
                breakMinutes = timer.breakDurationMinutes,
                onSelectMode = { mode ->
                    haptics.tick()
                    onSelectMode(mode)
                }
            )

            // 3. Subject Filter Row ("All", user subjects, "+ Add" — zero hardcoded defaults)
            SubjectFilterRow(
                subjects = state.subjects,
                selectedSubjectId = timer.selectedSubjectId,
                onSelectSubject = { id ->
                    haptics.tick()
                    onSelectSubject(id)
                },
                onDeleteSubject = { id ->
                    haptics.confirm()
                    onDeleteSubject(id)
                },
                onOpenAddDialog = { addSubjectOpen = true }
            )

            // 4. Quick Clock Style & Font Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = colors.pillBg,
                    border = BorderStroke(1.dp, colors.cardBorder),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable {
                            haptics.tick()
                            styleSheetOpen = true
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Palette,
                            contentDescription = null,
                            tint = colors.accentStart,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "${strings.clockStyleLabel(timer.clockStyle)} · ${timer.clockFont.label}",
                            color = colors.textPrimary,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            // 4b. Sleek Task & Tomato Indicator Pill directly above the clock
            Surface(
                shape = RoundedCornerShape(50),
                color = colors.cardSurface,
                border = BorderStroke(
                    1.dp,
                    selectedTaskObj?.let { Color(it.priority.colorHex).copy(alpha = 0.42f) } ?: colors.cardBorder
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 360.dp)
                    .clip(RoundedCornerShape(50))
                    .clickable {
                        haptics.tick()
                        taskPickerOpen = true
                    }
            ) {
                if (selectedTaskObj != null) {
                    val prioColor = Color(selectedTaskObj.priority.colorHex)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 10.dp, end = 8.dp, top = 7.dp, bottom = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Circular completion checkbox on left
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(if (selectedTaskObj.completed) colors.success else Color.Transparent)
                                .border(
                                    width = 1.6.dp,
                                    color = if (selectedTaskObj.completed) colors.success else prioColor,
                                    shape = CircleShape
                                )
                                .clickable {
                                    val xp = onToggleTaskCompleted(selectedTaskObj.id)
                                    haptics.confirm()
                                    if (xp > 0) onShowToast("+${xp} XP")
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selectedTaskObj.completed) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Complete task",
                                    tint = Color.White,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }

                        // Subtle priority color dot
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(prioColor)
                        )

                        // Task title
                        Text(
                            text = selectedTaskObj.title,
                            color = if (selectedTaskObj.completed) colors.textSecondary else colors.textPrimary,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )

                        // Custom Canvas Pomodoro tomato/dot icons
                        PomodoroDotsRow(
                            completed = selectedTaskObj.completedPomodoros,
                            estimated = selectedTaskObj.estimatedPomodoros,
                            filledColor = Color(0xFFFB7185),
                            emptyStrokeColor = colors.textMuted.copy(alpha = 0.55f),
                            dotSize = 10.dp,
                            maxVisibleIcons = 5
                        )

                        // Small x button to clear/switch the task
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(colors.pillBg)
                                .clickable {
                                    haptics.tick()
                                    onSelectTask(null)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear focus task",
                                tint = colors.textSecondary,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.TaskAlt,
                            contentDescription = null,
                            tint = colors.accentStart,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = timer.selectedTaskTitle ?: strings.timerPickTask,
                            color = if (timer.selectedTaskTitle != null) colors.textPrimary else colors.textSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // 5. Interactive 60-120fps Drag-Ring Timer Dial
            InteractiveTimerDial(
                timer = timer,
                subjectName = selectedSubject?.name,
                subjectColor = selectedSubjectColor,
                onDragDurationChange = onDialDurationChange,
                dialSize = 264.dp,
                isFullscreen = false,
                onDoubleTap = onEnterFullscreen,
                celebrationBurstTrigger = state.celebrationBurstTrigger,
                ghostPaceFraction = state.insights.ghostPace.paceFractionOfGoal
            )

            // 5b. Clean 4-icon Quick Action Bar directly below the clock:
            // Strict Mode | Timer Mode | Fullscreen | White Noise
            val quickSoundActive = !timer.soundMuted && timer.ambientSound != AmbientSound.OFF
            Surface(
                shape = RoundedCornerShape(50),
                color = colors.cardSurface,
                border = BorderStroke(1.dp, colors.cardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 330.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ClockQuickActionIcon(
                        icon = Icons.Rounded.Lock,
                        label = "Strict",
                        active = timer.strictModeEnabled,
                        enabled = !timer.isRunning,
                        onClick = {
                            haptics.tick()
                            onToggleStrictMode(!timer.strictModeEnabled)
                        }
                    )
                    ClockQuickActionIcon(
                        icon = Icons.Rounded.Schedule,
                        label = when (timer.mode) {
                            TimerMode.FOCUS -> "Pomo"
                            TimerMode.COUNT_UP -> "Timer"
                            TimerMode.BREAK -> "Break"
                        },
                        active = timer.continuousModeEnabled || timer.mode != TimerMode.FOCUS,
                        enabled = true,
                        onClick = {
                            haptics.tick()
                            timerModeSheetOpen = true
                        }
                    )
                    ClockQuickActionIcon(
                        icon = Icons.Rounded.OpenInFull,
                        label = "Full",
                        active = false,
                        enabled = true,
                        onClick = {
                            haptics.tick()
                            onEnterFullscreen()
                        }
                    )
                    ClockQuickActionIcon(
                        icon = if (quickSoundActive) Icons.Rounded.GraphicEq else Icons.Rounded.MusicNote,
                        label = "Noise",
                        active = quickSoundActive,
                        enabled = true,
                        onClick = {
                            haptics.tick()
                            audioSheetOpen = true
                        }
                    )
                }
            }
            if (state.insights.ghostPace.caption.isNotBlank()) {
                val gp = state.insights.ghostPace
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (gp.deltaVsYesterday >= 0) {
                        colors.success.copy(alpha = if (colors.isDark) 0.14f else 0.10f)
                    } else {
                        colors.pillBg
                    },
                    border = BorderStroke(
                        1.dp,
                        if (gp.deltaVsYesterday >= 0) colors.success.copy(alpha = 0.36f) else colors.cardBorder
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.TrendingUp,
                            contentDescription = null,
                            tint = if (gp.deltaVsYesterday >= 0) colors.success else colors.textSecondary,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = gp.caption,
                            color = if (gp.deltaVsYesterday >= 0) colors.success else colors.textSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            if (!timer.isRunning) {
                Text(
                    text = strings.fullscreenDoubleTapHint,
                    color = colors.textSubtle,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Daily "Anchor Task" Pin — just ONE main task for today (resets at local midnight)
            val anchorTitle = state.personalization.anchorTaskTitle
            val anchorDone = state.personalization.anchorTaskCompleted
            val anchorCheckScale by animateFloatAsState(
                targetValue = if (anchorDone) 1f else 0.85f,
                animationSpec = tween(220, easing = FastOutSlowInEasing),
                label = "anchorCheckScale"
            )
            Surface(
                shape = RoundedCornerShape(50),
                color = when {
                    !anchorTitle.isNullOrBlank() && anchorDone -> colors.success.copy(alpha = 0.14f)
                    !anchorTitle.isNullOrBlank() -> colors.accentStart.copy(alpha = 0.12f)
                    else -> colors.pillBg
                },
                border = BorderStroke(
                    1.dp,
                    when {
                        !anchorTitle.isNullOrBlank() && anchorDone -> colors.success.copy(alpha = 0.45f)
                        !anchorTitle.isNullOrBlank() -> colors.accentStart.copy(alpha = 0.36f)
                        else -> colors.cardBorder
                    }
                ),
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable {
                        haptics.tick()
                        anchorSheetOpen = true
                    }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    if (!anchorTitle.isNullOrBlank()) {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .graphicsLayer {
                                    scaleX = anchorCheckScale
                                    scaleY = anchorCheckScale
                                }
                                .clip(CircleShape)
                                .background(if (anchorDone) colors.success else Color.Transparent)
                                .border(
                                    1.5.dp,
                                    if (anchorDone) colors.success else colors.accentStart,
                                    CircleShape
                                )
                                .clickable {
                                    haptics.confirm()
                                    onToggleAnchorTaskCompleted()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (anchorDone) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Anchor task completed",
                                    tint = Color.White,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                        Text(
                            text = anchorTitle,
                            color = if (anchorDone) colors.textSecondary else colors.textPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 220.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Flag,
                            contentDescription = null,
                            tint = colors.accentStart,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Pin today's Anchor Task",
                            color = colors.textSecondary,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
            }

            // 6. Focus Task Card
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        haptics.tick()
                        taskPickerOpen = true
                    },
                shape = RoundedCornerShape(18.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    horizontal = 14.dp,
                    vertical = 11.dp
                )
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.accentStart.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.TaskAlt,
                                contentDescription = null,
                                tint = colors.accentStart,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = timer.selectedTaskTitle ?: strings.timerFreeFocus,
                                color = colors.textPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (timer.selectedTaskTitle != null) {
                                    strings.timerPickTask
                                } else {
                                    strings.timerQuickAddTask
                                },
                                color = colors.textSecondary,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = colors.accentStart.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, colors.accentStart.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable {
                                haptics.tick()
                                taskPickerOpen = true
                            }
                    ) {
                        Text(
                            text = strings.timerManage,
                            color = colors.accentStart,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            // 6b. Energy-Aware Check-In Strip + Low-Energy 15m gentle suggestion pill
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    EnergyLevel.entries.forEach { lvl ->
                        val selected = timer.energyLevel == lvl
                        val label = when (lvl) {
                            EnergyLevel.FRESH -> strings.energyFresh
                            EnergyLevel.NORMAL -> strings.energyNormal
                            EnergyLevel.LOW -> strings.energyLow
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (selected) colors.accentStart.copy(alpha = 0.16f) else colors.cardSurface,
                            border = BorderStroke(
                                1.dp,
                                if (selected) colors.accentStart else colors.cardBorder
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(50))
                                .clickable {
                                    haptics.tick()
                                    onSelectEnergyLevel(lvl)
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)
                            ) {
                                Icon(
                                    imageVector = when (lvl) {
                                        EnergyLevel.FRESH -> Icons.Rounded.Bolt
                                        EnergyLevel.NORMAL -> Icons.Rounded.BatteryChargingFull
                                        EnergyLevel.LOW -> Icons.Rounded.Schedule
                                    },
                                    contentDescription = null,
                                    tint = if (selected) colors.accentStart else colors.textSecondary,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = label,
                                    color = if (selected) colors.accentStart else colors.textSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                AnimatedVisibility(visible = timer.energyLevel == EnergyLevel.LOW && timer.mode == TimerMode.FOCUS && timer.focusDurationMinutes > 15 && !timer.isRunning) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = colors.success.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, colors.success.copy(alpha = 0.42f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(50))
                            .clickable {
                                haptics.confirm()
                                onSetFocusPreset(15)
                                onShowToast(strings.energyApplied15mToast)
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = strings.energySuggest15m,
                                color = colors.textPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = strings.energyApplyBtn,
                                color = colors.success,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }

            // 6c. Strict Mode Toggle right above Start Focus
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (timer.strictModeEnabled) colors.accentStart.copy(alpha = 0.16f) else colors.cardSurface,
                    border = BorderStroke(
                        1.dp,
                        if (timer.strictModeEnabled) colors.accentStart else colors.cardBorder
                    ),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(enabled = !timer.isRunning) {
                            haptics.tick()
                            onToggleStrictMode(!timer.strictModeEnabled)
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = if (timer.strictModeEnabled) colors.accentStart else colors.textSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (timer.strictModeEnabled) strings.strictModeOnLabel else strings.strictModeLabel,
                            color = if (timer.strictModeEnabled) colors.accentStart else colors.textPrimary,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = colors.pillBg,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable {
                            haptics.tick()
                            strictInfoOpen = true
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = colors.textSecondary,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "+25 XP",
                            color = colors.accentStart,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            // 7. Primary Controls Row (Start/Pause/Resume + Reset/Finish + Fullscreen + Ambient Audio)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val lockRipple = remember { androidx.compose.animation.core.Animatable(0f) }
                LaunchedEffect(timer.isRunning) {
                    if (timer.isRunning) {
                        lockRipple.snapTo(0f)
                        lockRipple.animateTo(
                            targetValue = 1f,
                            animationSpec = androidx.compose.animation.core.tween(540)
                        )
                    }
                }
                Box(modifier = Modifier.weight(1f)) {
                    GradientPillButton(
                        onClick = {
                            if (timer.isRunning) onPause() else onStartOrResume()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = if (timer.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = when {
                                timer.isRunning -> strings.timerPause
                                timer.isPaused -> strings.timerResume
                                timer.mode == TimerMode.BREAK -> strings.timerStartBreak
                                timer.mode == TimerMode.COUNT_UP -> strings.timerStartTimer
                                else -> strings.timerStartFocus
                            },
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (lockRipple.value in 0.01f..0.99f) {
                        androidx.compose.foundation.Canvas(
                            modifier = Modifier
                                .matchParentSize()
                                .clip(RoundedCornerShape(50))
                        ) {
                            drawCircle(
                                color = Color.White.copy(alpha = (1f - lockRipple.value) * 0.38f),
                                radius = size.width * 0.65f * lockRipple.value,
                                center = androidx.compose.ui.geometry.Offset(size.width / 2f, size.height / 2f)
                            )
                        }
                    }
                }

                // Reset / Finish button
                val showFinish = timer.mode == TimerMode.COUNT_UP && (timer.isRunning || timer.isPaused)
                Surface(
                    shape = RoundedCornerShape(50),
                    color = colors.cardSurface,
                    border = BorderStroke(1.dp, colors.cardBorder),
                    modifier = Modifier
                        .height(44.dp)
                        .clip(RoundedCornerShape(50))
                        .clickable {
                            haptics.tick()
                            if (showFinish) onFinishCountUp() else onReset()
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (showFinish) Icons.Rounded.Stop else Icons.Rounded.Refresh,
                            contentDescription = if (showFinish) strings.timerFinishLog else strings.timerReset,
                            tint = colors.textPrimary,
                            modifier = Modifier.size(17.dp)
                        )
                        Text(
                            text = if (showFinish) strings.timerFinishLog else strings.timerReset,
                            color = colors.textPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                // Ambient Audio Picker icon button
                val soundActive = timer.ambientSound != AmbientSound.OFF
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(if (soundActive) colors.accentStart.copy(alpha = 0.18f) else colors.cardSurface)
                        .border(
                            1.dp,
                            if (soundActive) colors.accentStart else colors.cardBorder,
                            CircleShape
                        )
                        .clickable {
                            haptics.tick()
                            audioSheetOpen = true
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (soundActive) Icons.Rounded.GraphicEq else Icons.Rounded.MusicNote,
                        contentDescription = strings.timerSoundAudioTitle,
                        tint = if (soundActive) colors.accentStart else colors.textPrimary,
                        modifier = Modifier.size(19.dp)
                    )
                    if (soundActive) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(7.dp)
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(colors.success)
                        )
                    }
                }
            }

            // 7b. Mid-session Extend Time (+5m / +10m) while Focus is running or paused,
            //     OR clear Skip Break button whenever Break is active or ready.
            if (timer.mode == TimerMode.FOCUS && (timer.isRunning || timer.isPaused)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf(5, 10).forEach { extra ->
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = colors.pillActiveBg,
                            border = BorderStroke(1.dp, colors.accentStart.copy(alpha = 0.42f)),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable {
                                    val now = System.currentTimeMillis()
                                    if (now - lastExtendTapMs < 350L) return@clickable
                                    lastExtendTapMs = now
                                    haptics.confirm()
                                    val added = onExtendSession(extra)
                                    if (added > 0) {
                                        onShowToast("+${added}m added")
                                    } else {
                                        onShowToast("Max session length reached")
                                    }
                                }
                        ) {
                            Text(
                                text = "+${extra}m",
                                color = colors.accentStart,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            } else if (timer.mode == TimerMode.BREAK) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = colors.pillBg,
                    border = BorderStroke(1.dp, colors.cardBorder),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable {
                            haptics.confirm()
                            onSkipBreak()
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "Skip Break",
                            tint = colors.accentStart,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Skip Break",
                            color = colors.textPrimary,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            // 8. Quick Duration Presets (Focus mode)
            if (timer.mode == TimerMode.FOCUS) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(25, 50, 120).forEach { mins ->
                        val active = timer.focusDurationMinutes == mins
                        val enabled = !timer.isRunning
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (active) colors.accentStart.copy(alpha = 0.18f) else colors.cardSurface,
                            border = BorderStroke(
                                1.dp,
                                if (active) colors.accentStart else colors.cardBorder
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(enabled = enabled) {
                                    haptics.tick()
                                    onSetFocusPreset(mins)
                                }
                        ) {
                            Text(
                                text = "$mins ${strings.commonMins.lowercase()}",
                                color = when {
                                    active -> colors.accentStart
                                    enabled -> colors.textPrimary
                                    else -> colors.textSecondary
                                },
                                fontSize = 12.5.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
                                maxLines = 1,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 10.dp)
                                    .graphicsLayer { alpha = if (enabled) 1f else 0.55f }
                            )
                        }
                    }
                }
            }

            // 9. Auto-Pomodoro Card (generous bottom scroll padding prevents Study Buddy overlap)
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    horizontal = 16.dp,
                    vertical = 14.dp
                )
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(colors.accentEnd.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Autorenew,
                                    contentDescription = null,
                                    tint = colors.accentEnd,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = strings.timerAutoPomodoro,
                                    color = colors.textPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = strings.timerAutoPomodoroSub,
                                    color = colors.textSecondary,
                                    fontSize = 11.5.sp
                                )
                            }
                        }

                        Switch(
                            checked = timer.autoPomodoroEnabled,
                            onCheckedChange = {
                                haptics.tick()
                                onToggleAutoPomodoro(it)
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = colors.accentStart,
                                uncheckedThumbColor = colors.textSecondary,
                                uncheckedTrackColor = colors.pillBg,
                                uncheckedBorderColor = colors.cardBorder
                            )
                        )
                    }

                    // Break duration selector chips (5m / 10m / 15m)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = strings.timerBreakLabel,
                            color = colors.textSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        listOf(5, 10, 15).forEach { bMin ->
                            val selected = timer.breakDurationMinutes == bMin
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (selected) colors.accentEnd.copy(alpha = 0.22f) else colors.pillBg,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) colors.accentEnd else colors.cardBorder
                                ),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable {
                                        haptics.tick()
                                        onSetBreakDuration(bMin)
                                    }
                            ) {
                                Text(
                                    text = "$bMin${strings.commonMinShort}",
                                    color = if (selected) colors.textPrimary else colors.textSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    // Continuous Mode toggle (auto-start next focus block without manual tap)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = "Continuous Mode",
                                color = colors.textPrimary,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Auto-start next focus block & skip breaks",
                                color = colors.textSecondary,
                                fontSize = 11.sp
                            )
                        }
                        Switch(
                            checked = timer.continuousModeEnabled,
                            onCheckedChange = {
                                haptics.tick()
                                onToggleContinuousMode(it)
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = colors.accentStart,
                                uncheckedThumbColor = colors.textSecondary,
                                uncheckedTrackColor = colors.pillBg,
                                uncheckedBorderColor = colors.cardBorder
                            )
                        )
                    }

                }
            }
            }
        }

        if (strictInfoOpen) {
            AlertDialog(
                onDismissRequest = { strictInfoOpen = false },
                containerColor = colors.cardSurfaceElevated,
                title = {
                    Text(
                        text = strings.strictInfoTitle,
                        color = colors.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Text(
                        text = strings.strictInfoBody,
                        color = colors.textSecondary,
                        fontSize = 13.sp,
                        lineHeight = 19.sp
                    )
                },
                confirmButton = {
                    TextButton(onClick = { strictInfoOpen = false }) {
                        Text(
                            text = strings.commonDone,
                            color = colors.accentStart,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            )
        }

        // --- Modal Sheets ---

        // Add Subject Dialog
        AddSubjectDialog(
            visible = addSubjectOpen,
            onDismiss = { addSubjectOpen = false },
            onAdd = { name, colorHex ->
                onAddSubject(name, colorHex)
                addSubjectOpen = false
            }
        )

        // Clock Style & Font Picker Sheet (All 9 styles with lock badges + All 6 fonts)
        ClockStyleAndFontSheet(
            visible = styleSheetOpen,
            activeStyle = timer.clockStyle,
            activeFont = timer.clockFont,
            personalization = state.personalization,
            spendableXp = state.spendableXp,
            onSelectStyle = onSelectClockStyle,
            onSelectFont = onSelectClockFont,
            onUnlockClockStyle = { style ->
                when (onUnlockCustomization("clock", style.key, style.costXp)) {
                    "unlocked" -> {
                        onShowToast(strings.moreUnlockedAppliedFmt.format(strings.clockStyleLabel(style)))
                        true
                    }
                    "already_unlocked" -> {
                        onSelectClockStyle(style)
                        true
                    }
                    else -> {
                        onShowToast(strings.moreNeedXpOrCodeFmt.format(style.costXp))
                        false
                    }
                }
            },
            onOpenSpecialThemeDetail = {
                styleSheetOpen = false
                onOpenSpecialThemeDetail()
            },
            onDismiss = { styleSheetOpen = false }
        )

        // Shared Ambient Sound & Chime Picker Sheet (6 sounds + 5 chimes)
        SoundAndChimeSheet(
            visible = audioSheetOpen,
            ambientSound = timer.ambientSound,
            ambientVolume = timer.ambientVolume,
            chimeTone = timer.chimeTone,
            onSelectAmbientSound = onSelectAmbientSound,
            onAmbientVolumeChange = onAmbientVolumeChange,
            onSelectChimeTone = onSelectChimeTone,
            onPreviewChime = onPreviewChime,
            onDismiss = { audioSheetOpen = false }
        )

        // Quick Task Picker / Quick Add Sheet
        FocusTaskPickerSheet(
            visible = taskPickerOpen,
            tasks = state.tasks,
            selectedTaskId = timer.selectedTaskId,
            onSelectTask = { task ->
                onSelectTask(task)
                taskPickerOpen = false
            },
            onAddQuickTask = { title, duration ->
                onAddQuickTask(title, duration, timer.selectedSubjectId)
                taskPickerOpen = false
            },
            onOpenFullTasksTab = {
                taskPickerOpen = false
                onNavigateToTasks()
            },
            onDismiss = { taskPickerOpen = false }
        )

        PinnedExamModeSheet(
            visible = examSheetOpen,
            exams = upcomingExams,
            pinnedExamId = state.personalization.pinnedExamId,
            examModeEnabled = examWeekActive,
            onPinExam = { examId ->
                haptics.tick()
                onPinExam(examId)
            },
            onToggleExamMode = { enabled ->
                haptics.confirm()
                onToggleExamWeekMode(enabled)
                onShowToast(
                    if (enabled) "Exam Mode ON · Strict Blocker activated"
                    else "Exam Mode OFF · Previous blocker settings restored"
                )
            },
            onDismiss = { examSheetOpen = false }
        )

        AnchorTaskSheet(
            visible = anchorSheetOpen,
            tasks = state.tasks,
            currentAnchorId = state.personalization.anchorTaskId,
            currentAnchorTitle = state.personalization.anchorTaskTitle,
            currentAnchorDone = state.personalization.anchorTaskCompleted,
            onPickTask = { task ->
                haptics.confirm()
                onSetAnchorTask(task.id, task.title, task.completed)
                anchorSheetOpen = false
            },
            onSetCustomAnchor = { customTitle ->
                haptics.confirm()
                onSetAnchorTask(null, customTitle, false)
                anchorSheetOpen = false
            },
            onToggleComplete = {
                haptics.confirm()
                onToggleAnchorTaskCompleted()
            },
            onClearAnchor = {
                haptics.tick()
                onSetAnchorTask(null, null, false)
                anchorSheetOpen = false
            },
            onDismiss = { anchorSheetOpen = false }
        )

        if (timerModeSheetOpen) {
            AlertDialog(
                onDismissRequest = { timerModeSheetOpen = false },
                containerColor = colors.cardSurfaceElevated,
                title = {
                    Text(
                        text = "Timer Mode",
                        color = colors.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        TimerMode.entries.forEach { mode ->
                            val selected = timer.mode == mode
                            val label = when (mode) {
                                TimerMode.FOCUS -> "Pomodoro (${timer.focusDurationMinutes}m)"
                                TimerMode.COUNT_UP -> "Stopwatch (Count-up)"
                                TimerMode.BREAK -> "Break (${timer.breakDurationMinutes}m)"
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) colors.pillActiveBg else colors.pillBg,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) colors.accentStart else colors.cardBorder
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        haptics.tick()
                                        onSelectMode(mode)
                                        timerModeSheetOpen = false
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = label,
                                        color = if (selected) colors.accentStart else colors.textPrimary,
                                        fontSize = 13.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
                                    )
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = colors.accentStart,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = "Continuous Mode",
                                    color = colors.textPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Auto-start next focus block",
                                    color = colors.textSecondary,
                                    fontSize = 11.sp
                                )
                            }
                            Switch(
                                checked = timer.continuousModeEnabled,
                                onCheckedChange = {
                                    haptics.tick()
                                    onToggleContinuousMode(it)
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = colors.accentStart,
                                    uncheckedThumbColor = colors.textSecondary,
                                    uncheckedTrackColor = colors.pillBg,
                                    uncheckedBorderColor = colors.cardBorder
                                )
                            )
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { timerModeSheetOpen = false }) {
                        Text(
                            text = strings.commonDone,
                            color = colors.accentStart,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            )
        }
    }
}

@Composable
private fun ClockQuickActionIcon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val colors = StudyFlowTheme.colors
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .graphicsLayer { alpha = if (enabled) 1f else 0.55f }
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active) colors.accentStart else colors.textSecondary,
            modifier = Modifier.size(19.dp)
        )
        Text(
            text = label,
            color = if (active) colors.accentStart else colors.textSecondary,
            fontSize = 10.sp,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun TimerStatCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val colors = StudyFlowTheme.colors
    GlassCard(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            horizontal = 10.dp,
            vertical = 10.dp
        )
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = value,
                color = colors.textPrimary,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
            Text(
                text = label,
                color = colors.textSecondary,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ModeSwitcherPill(
    activeMode: TimerMode,
    breakMinutes: Int,
    onSelectMode: (TimerMode) -> Unit
) {
    val colors = StudyFlowTheme.colors
    val strings = LocalAppStrings.current
    val modes = TimerMode.entries
    val selectedIndex = modes.indexOf(activeMode).coerceAtLeast(0)
    val animatedIndexState = animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "modeIndicator"
    )
    val density = LocalDensity.current

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(RoundedCornerShape(50))
            .background(colors.cardSurface)
            .border(1.dp, colors.cardBorder, RoundedCornerShape(50))
            .padding(4.dp)
    ) {
        val segmentWidthPx = with(density) { (maxWidth / modes.size).toPx() }

        // GPU-translated sliding gradient pill (zero layout thrash)
        Box(
            modifier = Modifier
                .width(maxWidth / modes.size)
                .height(36.dp)
                .graphicsLayer {
                    translationX = animatedIndexState.value * segmentWidthPx
                }
                .clip(RoundedCornerShape(50))
                .background(Brush.horizontalGradient(listOf(colors.accentStart, colors.accentEnd)))
        )

        Row(modifier = Modifier.fillMaxSize()) {
            modes.forEach { mode ->
                val isSelected = mode == activeMode
                val label = when (mode) {
                    TimerMode.FOCUS -> strings.modeFocus
                    TimerMode.COUNT_UP -> strings.modeTimer
                    TimerMode.BREAK -> "${strings.modeBreak} (${breakMinutes}${strings.commonMinShort})"
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .clip(RoundedCornerShape(50))
                        .clickable { onSelectMode(mode) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        color = if (isSelected) Color.White else colors.textSecondary,
                        fontSize = 11.5.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun SubjectFilterRow(
    subjects: List<StudySubject>,
    selectedSubjectId: String?,
    onSelectSubject: (String?) -> Unit,
    onDeleteSubject: (String) -> Unit,
    onOpenAddDialog: () -> Unit
) {
    val colors = StudyFlowTheme.colors
    val strings = LocalAppStrings.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val allSelected = selectedSubjectId == null
        Surface(
            shape = RoundedCornerShape(50),
            color = if (allSelected) colors.accentStart.copy(alpha = 0.20f) else colors.pillBg,
            border = BorderStroke(1.dp, if (allSelected) colors.accentStart else colors.cardBorder),
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .clickable { onSelectSubject(null) }
        ) {
            Text(
                text = strings.commonAll,
                color = if (allSelected) colors.textPrimary else colors.textSecondary,
                fontSize = 12.sp,
                fontWeight = if (allSelected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
            )
        }

        subjects.forEach { subject ->
            val selected = subject.id == selectedSubjectId
            val dotColor = Color(subject.colorHex)
            Surface(
                shape = RoundedCornerShape(50),
                color = if (selected) dotColor.copy(alpha = 0.20f) else colors.pillBg,
                border = BorderStroke(1.dp, if (selected) dotColor else colors.cardBorder),
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable { onSelectSubject(subject.id) }
            ) {
                Row(
                    modifier = Modifier.padding(
                        start = 11.dp,
                        end = if (selected) 8.dp else 12.dp,
                        top = 7.dp,
                        bottom = 7.dp
                    ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                    Text(
                        text = subject.name,
                        color = if (selected) colors.textPrimary else colors.textSecondary,
                        fontSize = 12.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1
                    )
                    if (selected) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = strings.commonDelete,
                            tint = colors.textSecondary,
                            modifier = Modifier
                                .size(14.dp)
                                .clickable { onDeleteSubject(subject.id) }
                        )
                    }
                }
            }
        }

        // "+ Add" chip to create a custom color-tagged subject
        Surface(
            shape = RoundedCornerShape(50),
            color = Color.Transparent,
            border = BorderStroke(1.dp, colors.accentStart.copy(alpha = 0.55f)),
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .clickable(onClick = onOpenAddDialog)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    tint = colors.accentStart,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = strings.commonAdd,
                    color = colors.accentStart,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddSubjectDialog(
    visible: Boolean,
    onDismiss: () -> Unit,
    onAdd: (String, Long) -> Unit
) {
    val colors = StudyFlowTheme.colors
    val strings = LocalAppStrings.current
    var name by remember { mutableStateOf("") }
    var chosenColorHex by remember { mutableLongStateOf(StudyFlowUiState.SUBJECT_PALETTE.first()) }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(180)),
        exit = fadeOut(tween(160)),
        modifier = Modifier.fillMaxSize()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.62f))
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.Center
        ) {
            GlassCard(
                modifier = Modifier
                    .widthIn(max = 340.dp)
                    .padding(horizontal = 20.dp)
                    .clickable(enabled = false) {},
                shape = RoundedCornerShape(24.dp),
                elevated = true
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = strings.timerNewSubject,
                        color = colors.textPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedTextField(
                        value = name,
                        onValueChange = { if (it.length <= 24) name = it },
                        placeholder = { Text(strings.timerSubjectPlaceholder, color = colors.textSecondary) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = colors.textPrimary,
                            unfocusedTextColor = colors.textPrimary,
                            focusedBorderColor = colors.accentStart,
                            unfocusedBorderColor = colors.cardBorder,
                            cursorColor = colors.accentStart
                        )
                    )
                    Text(
                        text = strings.timerPickColor,
                        color = colors.textSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StudyFlowUiState.SUBJECT_PALETTE.forEach { hex ->
                            val selected = hex == chosenColorHex
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(Color(hex))
                                    .border(
                                        width = if (selected) 2.5.dp else 0.dp,
                                        color = Color.White,
                                        shape = CircleShape
                                    )
                                    .clickable { chosenColorHex = hex },
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = colors.pillBg,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(50))
                                .clickable(onClick = onDismiss)
                        ) {
                            Text(
                                text = strings.commonCancel,
                                color = colors.textSecondary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 11.dp),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                        GradientPillButton(
                            onClick = {
                                if (name.trim().isNotEmpty()) {
                                    onAdd(name.trim(), chosenColorHex)
                                    name = ""
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = strings.commonAdd,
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
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ClockStyleAndFontSheet(
    visible: Boolean,
    activeStyle: ClockStyle,
    activeFont: ClockFont,
    personalization: com.mayank.studyflow.data.PersonalizationState,
    spendableXp: Int,
    onSelectStyle: (ClockStyle) -> Unit,
    onSelectFont: (ClockFont) -> Unit,
    onUnlockClockStyle: (ClockStyle) -> Boolean,
    onOpenSpecialThemeDetail: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val colors = StudyFlowTheme.colors
    val strings = LocalAppStrings.current
    val haptics = LocalHapticsHelper.current
    var previewLockedStyle by remember { mutableStateOf<ClockStyle?>(null) }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(180)),
        exit = fadeOut(tween(160)),
        modifier = Modifier.fillMaxSize()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.62f))
                .clickable(onClick = {
                    previewLockedStyle = null
                    onDismiss()
                }),
            contentAlignment = Alignment.Center
        ) {
            GlassCard(
                modifier = Modifier
                    .widthIn(max = 360.dp)
                    .padding(horizontal = 18.dp, vertical = 24.dp)
                    .clickable(enabled = false) {},
                shape = RoundedCornerShape(24.dp),
                elevated = true
            ) {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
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
                                imageVector = Icons.Rounded.Palette,
                                contentDescription = null,
                                tint = colors.accentStart,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = strings.timerClockStyleAndFont,
                                color = colors.textPrimary,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(colors.pillBg)
                                .clickable(onClick = {
                                    previewLockedStyle = null
                                    onDismiss()
                                }),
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

                    val previewPhase: androidx.compose.runtime.State<Float>
                    val previewPulse: androidx.compose.runtime.State<Float>
                    if (LocalAnimationsActive.current) {
                        val previewTransition = rememberInfiniteTransition(label = "sheetClockPreviews")
                        previewPhase = previewTransition.animateFloat(
                            initialValue = 0f,
                            targetValue = 1f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(durationMillis = 4_400, easing = LinearEasing),
                                repeatMode = RepeatMode.Restart
                            ),
                            label = "sheetPreviewPhase"
                        )
                        previewPulse = previewTransition.animateFloat(
                            initialValue = 0f,
                            targetValue = 1f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(durationMillis = 2_400, easing = FastOutSlowInEasing),
                                repeatMode = RepeatMode.Reverse
                            ),
                            label = "sheetPreviewPulse"
                        )
                    } else {
                        previewPhase = rememberUpdatedState(0f)
                        previewPulse = rememberUpdatedState(0.5f)
                    }

                    Text(
                        text = strings.timerClockStylesPreview,
                        color = colors.textSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ClockStyle.entries.forEach { style ->
                            val isUnlocked = PersonalizationCatalog.isClockStyleUnlocked(style, personalization)
                            val selected = style == activeStyle && isUnlocked
                            val isPreviewing = previewLockedStyle == style
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = when {
                                    selected -> colors.accentStart.copy(alpha = 0.18f)
                                    isPreviewing -> colors.warning.copy(alpha = 0.14f)
                                    else -> colors.pillBg
                                },
                                border = BorderStroke(
                                    width = if (selected || isPreviewing) 2.dp else 1.dp,
                                    color = when {
                                        selected -> colors.accentStart
                                        isPreviewing -> colors.warning
                                        else -> colors.cardBorder
                                    }
                                ),
                                modifier = Modifier
                                    .width(96.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        haptics.tick()
                                        if (!isUnlocked) {
                                            if (PersonalizationCatalog.isNewYearSpecialEntry("clock", style.key, personalization)) {
                                                previewLockedStyle = null
                                                onOpenSpecialThemeDetail()
                                            } else {
                                                previewLockedStyle = style
                                            }
                                        } else {
                                            previewLockedStyle = null
                                            onSelectStyle(style)
                                        }
                                    }
                            ) {
                                Box {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 8.dp, vertical = 10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        ClockStyleMiniPreview(
                                            style = style,
                                            modifier = Modifier.size(60.dp),
                                            phase = previewPhase.value,
                                            pulse = previewPulse.value
                                        )
                                        Text(
                                            text = strings.clockStyleLabel(style),
                                            color = if (selected) colors.textPrimary else colors.textSecondary,
                                            fontSize = 10.5.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                        )
                                    }
                                    if (!isUnlocked) {
                                        Surface(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(5.dp),
                                            shape = RoundedCornerShape(50),
                                            color = Color.Black.copy(alpha = 0.72f),
                                            border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.25f))
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Lock,
                                                    contentDescription = strings.commonLocked,
                                                    tint = Color(0xFFFBBF24),
                                                    modifier = Modifier.size(9.dp)
                                                )
                                                Text(
                                                    text = "${style.costXp}",
                                                    color = Color.White,
                                                    fontSize = 8.5.sp,
                                                    fontWeight = FontWeight.Bold,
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

                    // Inline Preview & Unlock panel when user taps a locked clock style
                    val lockedPreview = previewLockedStyle
                    if (lockedPreview != null && !PersonalizationCatalog.isClockStyleUnlocked(lockedPreview, personalization)) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = colors.pillBg,
                            border = BorderStroke(1.dp, colors.warning.copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                ClockStyleMiniPreview(
                                    style = lockedPreview,
                                    modifier = Modifier.size(64.dp),
                                    phase = previewPhase.value,
                                    pulse = previewPulse.value
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = strings.clockStyleLabel(lockedPreview),
                                        color = colors.textPrimary,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${strings.xpShopBalancePrefix}: $spendableXp XP",
                                        color = colors.textSecondary,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                    GradientPillButton(
                                        onClick = {
                                            haptics.tick()
                                            if (onUnlockClockStyle(lockedPreview)) {
                                                previewLockedStyle = null
                                            }
                                        },
                                        horizontalPadding = 12.dp,
                                        verticalPadding = 7.dp
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Star,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = strings.moreUnlockForXpFmt.format(lockedPreview.costXp),
                                            color = Color.White,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = strings.timerClockFontsCount,
                        color = colors.textSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ClockFont.entries.forEach { font ->
                            val selected = font == activeFont
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) colors.accentEnd.copy(alpha = 0.20f) else colors.pillBg,
                                border = BorderStroke(
                                    width = if (selected) 1.8.dp else 1.dp,
                                    color = if (selected) colors.accentEnd else colors.cardBorder
                                ),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        haptics.tick()
                                        onSelectFont(font)
                                    }
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "25:00",
                                        style = font.toClockTextStyle(
                                            fontSize = 16.sp,
                                            color = if (selected) colors.textPrimary else colors.textSecondary
                                        )
                                    )
                                    Text(
                                        text = font.label,
                                        color = if (selected) colors.textPrimary else colors.textSecondary,
                                        fontSize = 10.5.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }

                    GradientPillButton(
                        onClick = onDismiss,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = strings.commonDone,
                            color = Color.White,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FocusTaskPickerSheet(
    visible: Boolean,
    tasks: List<FocusTaskOption>,
    selectedTaskId: String?,
    onSelectTask: (FocusTaskOption?) -> Unit,
    onAddQuickTask: (String, Int) -> Unit,
    onOpenFullTasksTab: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = StudyFlowTheme.colors
    val strings = LocalAppStrings.current
    var quickTitle by remember { mutableStateOf("") }
    var quickDuration by remember { mutableIntStateOf(25) }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(180)),
        exit = fadeOut(tween(160)),
        modifier = Modifier.fillMaxSize()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.62f))
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.Center
        ) {
            GlassCard(
                modifier = Modifier
                    .widthIn(max = 360.dp)
                    .padding(horizontal = 18.dp, vertical = 24.dp)
                    .clickable(enabled = false) {},
                shape = RoundedCornerShape(24.dp),
                elevated = true
            ) {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.timerPickTask,
                            color = colors.textPrimary,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(colors.pillBg)
                                .clickable(onClick = onDismiss),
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

                    // Free Focus option
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (selectedTaskId == null) colors.accentStart.copy(alpha = 0.18f) else colors.pillBg,
                        border = BorderStroke(1.dp, if (selectedTaskId == null) colors.accentStart else colors.cardBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelectTask(null) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = strings.timerFreeFocus,
                                color = colors.textPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (selectedTaskId == null) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = colors.accentStart,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    // Existing saved tasks
                    tasks.filter { !it.completed }.take(6).forEach { task ->
                        val selected = task.id == selectedTaskId
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) colors.accentEnd.copy(alpha = 0.18f) else colors.pillBg,
                            border = BorderStroke(1.dp, if (selected) colors.accentEnd else colors.cardBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSelectTask(task) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = task.title,
                                        color = colors.textPrimary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${task.durationMinutes} ${strings.commonMinShort}",
                                        color = colors.textSecondary,
                                        fontSize = 11.sp
                                    )
                                }
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = colors.accentEnd,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Quick add task right from Timer screen
                    Text(
                        text = strings.timerQuickAddTask,
                        color = colors.textSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    OutlinedTextField(
                        value = quickTitle,
                        onValueChange = { if (it.length <= 60) quickTitle = it },
                        placeholder = { Text(strings.timerTaskTitlePlaceholder, color = colors.textSecondary) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = colors.textPrimary,
                            unfocusedTextColor = colors.textPrimary,
                            focusedBorderColor = colors.accentStart,
                            unfocusedBorderColor = colors.cardBorder,
                            cursorColor = colors.accentStart
                        )
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf(25, 45, 60).forEach { mins ->
                            val active = quickDuration == mins
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (active) colors.accentStart.copy(alpha = 0.20f) else colors.pillBg,
                                border = BorderStroke(1.dp, if (active) colors.accentStart else colors.cardBorder),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable { quickDuration = mins }
                            ) {
                                Text(
                                    text = "$mins${strings.commonMinShort}",
                                    color = if (active) colors.textPrimary else colors.textSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = colors.pillBg,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(50))
                                .clickable(onClick = onOpenFullTasksTab)
                        ) {
                            Text(
                                text = strings.timerOpenTasks,
                                color = colors.textPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 11.dp)
                            )
                        }
                        GradientPillButton(
                            onClick = {
                                if (quickTitle.trim().isNotEmpty()) {
                                    onAddQuickTask(quickTitle.trim(), quickDuration)
                                    quickTitle = ""
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = strings.timerAddAndLock,
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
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

@Composable
private fun PinnedExamModeSheet(
    visible: Boolean,
    exams: List<Pair<PlannerTarget, Int>>,
    pinnedExamId: String?,
    examModeEnabled: Boolean,
    onPinExam: (String?) -> Unit,
    onToggleExamMode: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = StudyFlowTheme.colors
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(180, easing = FastOutSlowInEasing)),
        exit = fadeOut(tween(150, easing = FastOutSlowInEasing)),
        modifier = Modifier.fillMaxSize()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.56f))
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.Center
        ) {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 380.dp)
                    .padding(horizontal = 20.dp)
                    .clickable(enabled = false) {},
                shape = RoundedCornerShape(24.dp),
                elevated = true
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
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
                                imageVector = Icons.Rounded.Event,
                                contentDescription = null,
                                tint = colors.accentStart,
                                modifier = Modifier.size(19.dp)
                            )
                            Text(
                                text = "Exam Countdown & Mode",
                                color = colors.textPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(colors.pillBg)
                                .clickable(onClick = onDismiss),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close",
                                tint = colors.textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    // One-tap Exam Mode toggle that also enables strictest Distraction Lock + Reels/Shorts Blocker
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (examModeEnabled) colors.accentStart.copy(alpha = 0.14f) else colors.pillBg,
                        border = BorderStroke(
                            1.dp,
                            if (examModeEnabled) colors.accentStart.copy(alpha = 0.45f) else colors.cardBorder
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(9.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Shield,
                                    contentDescription = null,
                                    tint = if (examModeEnabled) colors.accentStart else colors.textSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column {
                                    Text(
                                        text = "Exam Mode",
                                        color = colors.textPrimary,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Locks Reels, Shorts & strict limits during focus hours (06:00–23:00)",
                                        color = colors.textSecondary,
                                        fontSize = 10.5.sp,
                                        lineHeight = 14.sp
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Switch(
                                checked = examModeEnabled,
                                onCheckedChange = onToggleExamMode,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = colors.accentStart
                                )
                            )
                        }
                    }

                    Text(
                        text = "PIN PRIMARY EXAM",
                        color = colors.textSecondary,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )

                    if (exams.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = colors.pillBg,
                            border = BorderStroke(1.dp, colors.cardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Add an exam date in the Calendar tab to pin its countdown right on your Timer.",
                                color = colors.textSecondary,
                                fontSize = 12.sp,
                                lineHeight = 17.sp,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            exams.forEach { (exam, days) ->
                                val isPinned = if (pinnedExamId.isNullOrBlank()) {
                                    exam.id == exams.first().first.id
                                } else {
                                    exam.id == pinnedExamId
                                }
                                val daysText = if (days == 0) "Today" else if (days == 1) "1 day left" else "$days days left"
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isPinned) colors.accentStart.copy(alpha = 0.14f) else colors.pillBg,
                                    border = BorderStroke(
                                        width = if (isPinned) 1.3.dp else 1.dp,
                                        color = if (isPinned) colors.accentStart else colors.cardBorder
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { onPinExam(exam.id) }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = exam.name,
                                                color = colors.textPrimary,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${exam.examDateKey} · $daysText",
                                                color = if (isPinned) colors.accentStart else colors.textSecondary,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }
                                        if (isPinned) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = "Pinned",
                                                tint = colors.accentStart,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    GradientPillButton(
                        onClick = onDismiss,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Done",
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

@Composable
private fun AnchorTaskSheet(
    visible: Boolean,
    tasks: List<FocusTaskOption>,
    currentAnchorId: String?,
    currentAnchorTitle: String?,
    currentAnchorDone: Boolean,
    onPickTask: (FocusTaskOption) -> Unit,
    onSetCustomAnchor: (String) -> Unit,
    onToggleComplete: () -> Unit,
    onClearAnchor: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = StudyFlowTheme.colors
    var customInput by remember(visible) { mutableStateOf("") }
    val activeTasks = remember(tasks) { tasks.filter { !it.completed }.take(8) }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(180, easing = FastOutSlowInEasing)),
        exit = fadeOut(tween(150, easing = FastOutSlowInEasing)),
        modifier = Modifier.fillMaxSize()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.56f))
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.Center
        ) {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 380.dp)
                    .padding(horizontal = 20.dp)
                    .clickable(enabled = false) {},
                shape = RoundedCornerShape(24.dp),
                elevated = true
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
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
                                imageVector = Icons.Rounded.Flag,
                                contentDescription = null,
                                tint = colors.accentStart,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Today's Anchor Task",
                                color = colors.textPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(colors.pillBg)
                                .clickable(onClick = onDismiss),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close",
                                tint = colors.textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    Text(
                        text = "Pick ONE main goal for today. Resets automatically at midnight.",
                        color = colors.textSecondary,
                        fontSize = 11.5.sp
                    )

                    if (!currentAnchorTitle.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (currentAnchorDone) colors.success.copy(alpha = 0.14f) else colors.accentStart.copy(alpha = 0.12f),
                            border = BorderStroke(
                                1.dp,
                                if (currentAnchorDone) colors.success.copy(alpha = 0.40f) else colors.accentStart.copy(alpha = 0.36f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable(onClick = onToggleComplete)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(if (currentAnchorDone) colors.success else Color.Transparent)
                                            .border(
                                                1.5.dp,
                                                if (currentAnchorDone) colors.success else colors.accentStart,
                                                CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (currentAnchorDone) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = currentAnchorTitle,
                                        color = colors.textPrimary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = "Clear",
                                    color = colors.textSecondary,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .clickable(onClick = onClearAnchor)
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = customInput,
                            onValueChange = { customInput = it.take(80) },
                            singleLine = true,
                            placeholder = { Text("Type your #1 task for today…", fontSize = 12.sp) },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = colors.accentStart,
                                unfocusedBorderColor = colors.cardBorder,
                                focusedTextColor = colors.textPrimary,
                                unfocusedTextColor = colors.textPrimary
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (customInput.isNotBlank()) colors.accentStart else colors.cardBorder,
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(enabled = customInput.isNotBlank()) {
                                    onSetCustomAnchor(customInput.trim())
                                }
                        ) {
                            Text(
                                text = "Pin",
                                color = Color.White,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp)
                            )
                        }
                    }

                    if (activeTasks.isNotEmpty()) {
                        Text(
                            text = "OR PICK FROM TASKS",
                            color = colors.textSecondary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            activeTasks.forEach { task ->
                                val selected = task.id == currentAnchorId
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) colors.accentStart.copy(alpha = 0.14f) else colors.pillBg,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) colors.accentStart else colors.cardBorder
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onPickTask(task) }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 9.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = task.title,
                                            color = colors.textPrimary,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = colors.accentStart,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}


