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
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mayank.studyflow.data.AmbientSound
import com.mayank.studyflow.data.ChimeTone
import com.mayank.studyflow.data.ClockFont
import com.mayank.studyflow.data.ClockStyle
import com.mayank.studyflow.data.FocusTaskOption
import com.mayank.studyflow.data.StudyFlowUiState
import com.mayank.studyflow.data.StudySubject
import com.mayank.studyflow.data.TimerMode
import com.mayank.studyflow.ui.components.ClockStyleMiniPreview
import com.mayank.studyflow.ui.components.InteractiveTimerDial
import com.mayank.studyflow.ui.components.SoundAndChimeSheet
import com.mayank.studyflow.ui.theme.GlassCard
import com.mayank.studyflow.ui.theme.GradientPillButton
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
    onToggleAutoFullscreen: (Boolean) -> Unit,
    onSelectEnergyLevel: (EnergyLevel) -> Unit = {},
    onToggleStrictMode: (Boolean) -> Unit = {},
    onToggleExamWeekMode: (Boolean) -> Unit = {},
    onUnlockCustomization: (String, String, Int) -> String,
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

    val nearestExamInfo = remember(state.planner.targets) {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val now = Date()
        state.planner.targets.mapNotNull { t ->
            val d = runCatching { fmt.parse(t.examDateKey) }.getOrNull() ?: return@mapNotNull null
            val days = ((d.time - now.time) / 86_400_000L).toInt()
            if (days >= 0) t to days else null
        }.minByOrNull { it.second }
    }
    val examWeekActive = state.personalization.examWeekMinimalMode

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 168.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // EXAM-WEEK MINIMAL MODE (razor-clean distraction-free view when toggled ON)
            if (examWeekActive) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = colors.accentStart.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, colors.accentStart.copy(alpha = 0.38f)),
                    modifier = Modifier.fillMaxWidth()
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
                                    text = nearestExamInfo?.let { (exam, days) ->
                                        "${exam.name} · ${days}d"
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
            // Auto-suggest Exam-Week Minimal Mode banner when nearest exam <= 7 days away
            val examSoon = nearestExamInfo?.takeIf { it.second <= 7 }
            if (examSoon != null) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colors.accentStart.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, colors.accentStart.copy(alpha = 0.36f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable {
                            haptics.confirm()
                            onToggleExamWeekMode(true)
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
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
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = strings.examWeekBannerFmt.format(examSoon.first.name, examSoon.second),
                                color = colors.textPrimary,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = strings.examWeekTurnOnBtn,
                            color = colors.accentStart,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold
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

            // 5. Interactive 60-120fps Drag-Ring Timer Dial
            InteractiveTimerDial(
                timer = timer,
                subjectName = selectedSubject?.name,
                subjectColor = selectedSubjectColor,
                onDragDurationChange = onDialDurationChange,
                dialSize = 264.dp,
                isFullscreen = false
            )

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
                GradientPillButton(
                    onClick = {
                        if (timer.isRunning) onPause() else onStartOrResume()
                    },
                    modifier = Modifier.weight(1f)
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

                // Fullscreen Focus icon button
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(colors.cardSurface)
                        .border(1.dp, colors.cardBorder, CircleShape)
                        .clickable {
                            haptics.tick()
                            onEnterFullscreen()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.OpenInFull,
                        contentDescription = strings.timerFullscreen,
                        tint = colors.textPrimary,
                        modifier = Modifier.size(18.dp)
                    )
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

                    // Divider + Auto Fullscreen on Start toggle (defaults ON)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(colors.cardBorder.copy(alpha = 0.6f))
                    )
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
                                    .background(colors.accentStart.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.OpenInFull,
                                    contentDescription = null,
                                    tint = colors.accentStart,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = strings.timerAutoFullscreen,
                                    color = colors.textPrimary,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = strings.timerAutoFullscreenSub,
                                    color = colors.textSecondary,
                                    fontSize = 11.sp
                                )
                            }
                        }

                        Switch(
                            checked = timer.autoFullscreenOnStart,
                            onCheckedChange = {
                                haptics.tick()
                                onToggleAutoFullscreen(it)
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

                    val previewTransition = rememberInfiniteTransition(label = "sheetClockPreviews")
                    val previewPhase = previewTransition.animateFloat(
                        initialValue = 0f,
                        targetValue = 1f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(durationMillis = 4_400, easing = LinearEasing),
                            repeatMode = RepeatMode.Restart
                        ),
                        label = "sheetPreviewPhase"
                    )
                    val previewPulse = previewTransition.animateFloat(
                        initialValue = 0f,
                        targetValue = 1f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(durationMillis = 2_400, easing = FastOutSlowInEasing),
                            repeatMode = RepeatMode.Reverse
                        ),
                        label = "sheetPreviewPulse"
                    )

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
                                            previewLockedStyle = style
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
