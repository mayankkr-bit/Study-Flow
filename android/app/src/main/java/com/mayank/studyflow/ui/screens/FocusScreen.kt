package com.mayank.studyflow.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.mayank.studyflow.data.AmbientSound
import com.mayank.studyflow.data.ChimeSound
import com.mayank.studyflow.data.StudyFlowState
import com.mayank.studyflow.data.SubjectItem
import com.mayank.studyflow.data.TimerMode
import com.mayank.studyflow.data.formatHoursMins
import com.mayank.studyflow.service.ActiveTimerSnapshot
import com.mayank.studyflow.service.TimerService
import com.mayank.studyflow.ui.components.BuddyMood
import com.mayank.studyflow.ui.components.ClockDial
import com.mayank.studyflow.ui.components.FocusAudioModal
import com.mayank.studyflow.ui.components.FocusTaskPickerSheet
import com.mayank.studyflow.ui.components.StudyBuddyRobotCanvas
import com.mayank.studyflow.ui.components.SubjectColorModal
import com.mayank.studyflow.ui.theme.CornerSpreadPill
import com.mayank.studyflow.ui.theme.GlassCard
import com.mayank.studyflow.ui.theme.LocalStudyPalette

@Composable
fun FocusScreen(
    state: StudyFlowState,
    timer: ActiveTimerSnapshot,
    tiltX: Float,
    tiltY: Float,
    onScrollingChanged: (Boolean) -> Unit,
    onStartTimer: (TimerMode, Int) -> Unit,
    onPauseTimer: () -> Unit,
    onResumeTimer: () -> Unit,
    onStopTimer: (recordIfEligible: Boolean) -> Unit,
    onSelectModeHint: (TimerMode) -> Unit,
    onSelectSubject: (String?) -> Unit,
    onAddSubject: (String, Long) -> Unit,
    onUpdateSubject: (String, String, Long) -> Unit,
    onDeleteSubject: (String) -> Unit,
    onSelectTask: (String?) -> Unit,
    onQuickAddTask: (String, Int, String?) -> Unit,
    onOpenTasksTab: () -> Unit,
    onFocusMinutesChanged: (Int) -> Unit,
    onBreakMinutesChanged: (Int) -> Unit,
    onAutoPomodoroChanged: (Boolean) -> Unit,
    onToggleSound: () -> Unit,
    onSelectAmbient: (AmbientSound) -> Unit,
    onChangeVolume: (Float) -> Unit,
    onSelectChime: (ChimeSound) -> Unit,
    onUnlockSound: (AmbientSound) -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalStudyPalette.current
    val scrollState = rememberScrollState()
    LaunchedEffect(scrollState.isScrollInProgress) { onScrollingChanged(scrollState.isScrollInProgress) }

    var selectedMode by remember { mutableStateOf(TimerMode.FOCUS) }
    var focusMinutes by remember(state.lastFocusMinutes) { mutableIntStateOf(state.lastFocusMinutes) }
    var breakMinutes by remember(state.lastBreakMinutes) { mutableIntStateOf(state.lastBreakMinutes) }

    var editSubjectsMode by remember { mutableStateOf(false) }
    var showAddSubjectModal by remember { mutableStateOf(false) }
    var editingSubject by remember { mutableStateOf<SubjectItem?>(null) }
    var showTaskSheet by remember { mutableStateOf(false) }
    var showAudioModal by remember { mutableStateOf(false) }
    var showExitConfirm by remember { mutableStateOf(false) }

    val activeTask = state.tasks.firstOrNull { it.id == state.activeTaskId }
    val activeSubject = state.subjects.firstOrNull { it.id == state.activeSubjectId }
    val sessionActive = timer.isRunning || timer.isPaused

    val goalPct = (state.dailyGoalProgress * 100f).toInt().coerceIn(0, 999)

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 26.dp,
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 16.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(13.dp)
            ) {
        // 3 KPI Cards: Daily Study | Sessions | Daily Goal %
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KpiTile("Daily Study", formatHoursMins(state.todayMinutes), p.accent, Modifier.weight(1f))
            KpiTile("Sessions", "${state.todaySessionsCount}", p.accent2, Modifier.weight(1f))
            KpiTile("Daily Goal", "$goalPct%", if (goalPct >= 100) Color(0xFF10B981) else Color(0xFF34D399), Modifier.weight(1f))
        }

        // Mode Switcher: Focus / Timer Mode / Break (Xm)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(p.cardAlt)
                .border(BorderStroke(1.dp, p.border), RoundedCornerShape(14.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            TimerMode.entries.forEach { m ->
                val active = selectedMode == m
                val lbl = when (m) {
                    TimerMode.FOCUS -> "Focus"
                    TimerMode.TIMER -> "Timer Mode"
                    TimerMode.BREAK -> "Break (${breakMinutes}m)"
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (active) Brush.horizontalGradient(listOf(p.accent, p.accent2))
                            else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                        )
                        .clickable {
                            selectedMode = m
                            onSelectModeHint(m)
                        }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = lbl,
                        fontSize = 11.5.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        color = if (active) Color.White else p.textMuted,
                        maxLines = 1
                    )
                }
            }
        }

        // Subject Selector Row (starts empty, NO hardcoded subjects!)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // None / General pill
            SubjectPill(
                label = "All",
                color = p.accent,
                selected = state.activeSubjectId == null,
                onClick = { onSelectSubject(null) }
            )
            state.subjects.forEach { subj ->
                val sel = state.activeSubjectId == subj.id
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (sel) Color(subj.colorHex).copy(alpha = 0.24f) else p.cardBg)
                        .border(BorderStroke(1.dp, if (sel) Color(subj.colorHex) else p.border), RoundedCornerShape(50))
                        .clickable {
                            if (editSubjectsMode) editingSubject = subj else onSelectSubject(subj.id)
                        }
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(Color(subj.colorHex)))
                    Text(subj.name, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = p.textPrimary)
                    if (editSubjectsMode) {
                        Icon(
                            Icons.Rounded.Delete, null, tint = Color(0xFFF43F5E),
                            modifier = Modifier.size(14.dp).clickable { onDeleteSubject(subj.id) }
                        )
                    }
                }
            }
            // + Add button
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(p.accent.copy(alpha = 0.16f))
                    .border(1.dp, p.accent.copy(alpha = 0.45f), RoundedCornerShape(50))
                    .clickable { showAddSubjectModal = true }
                    .padding(horizontal = 11.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(Icons.Rounded.Add, null, tint = p.accent, modifier = Modifier.size(14.dp))
                Text("Add", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = p.accent)
            }
            if (state.subjects.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(if (editSubjectsMode) Color(0xFFF59E0B).copy(alpha = 0.24f) else p.cardBg)
                        .border(1.dp, if (editSubjectsMode) Color(0xFFF59E0B) else p.border, CircleShape)
                        .clickable { editSubjectsMode = !editSubjectsMode },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Edit, "Edit subjects", tint = if (editSubjectsMode) Color(0xFFF59E0B) else p.textMuted, modifier = Modifier.size(15.dp))
                }
            }
        }

        // Crisp Clock Dial with optional tilt parallax
        val displayMins = when (selectedMode) {
            TimerMode.FOCUS -> focusMinutes
            TimerMode.BREAK -> breakMinutes
            TimerMode.TIMER -> 0
        }
        val maxDragMins = if (selectedMode == TimerMode.BREAK) 60 else 180
        val dialProgress = when (selectedMode) {
            TimerMode.FOCUS -> (focusMinutes.toFloat() / 180f).coerceIn(0.02f, 1f)
            TimerMode.BREAK -> (breakMinutes.toFloat() / 60f).coerceIn(0.02f, 1f)
            TimerMode.TIMER -> 0.08f
        }
        val dialTime = if (selectedMode == TimerMode.TIMER) "00:00" else TimerService.formatMmSs(displayMins * 60)
        val dialSubtitle = when (selectedMode) {
            TimerMode.FOCUS -> if (activeSubject != null) activeSubject.name else "Drag ring to set (1–180m)"
            TimerMode.TIMER -> "Count-up · Min 10m to count"
            TimerMode.BREAK -> "Drag ring to set (1–60m)"
        }

        ClockDial(
            style = state.clockStyle,
            mode = selectedMode,
            progress = dialProgress,
            timeText = dialTime,
            subtitle = dialSubtitle,
            isRunning = false,
            dragEnabled = true,
            maxMinutes = maxDragMins,
            tiltX = tiltX,
            tiltY = tiltY,
            tiltEnabled = state.clockTiltEnabled,
            onMinutesDragged = { m ->
                if (selectedMode == TimerMode.BREAK) {
                    breakMinutes = m.coerceIn(1, 60)
                    onBreakMinutesChanged(breakMinutes)
                } else if (selectedMode == TimerMode.FOCUS) {
                    focusMinutes = m.coerceIn(1, 180)
                    onFocusMinutesChanged(focusMinutes)
                }
            },
            dialSize = 258.dp
        )

        // Focus Task Card (tap opens liquid-glass bottom sheet)
        GlassCard(
            modifier = Modifier.fillMaxWidth().clickable { showTaskSheet = true },
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("FOCUS TASK", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = p.textMuted, letterSpacing = 0.8.sp)
                    Text(
                        text = activeTask?.title ?: "Free Focus (tap to pick a task)",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = p.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = "+ Manage Tasks",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = p.accent,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(p.accent.copy(alpha = 0.14f))
                        .clickable { onOpenTasksTab() }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }

        // Start Focus pill button with animated sheen + Audio quick button
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            CornerSpreadPill(
                onClick = {
                    val mins = when (selectedMode) {
                        TimerMode.FOCUS -> focusMinutes
                        TimerMode.BREAK -> breakMinutes
                        TimerMode.TIMER -> 180
                    }
                    onStartTimer(selectedMode, mins)
                },
                showSheen = true,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(vertical = 15.dp)
            ) {
                Icon(Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = when (selectedMode) {
                        TimerMode.FOCUS -> "Start Focus"
                        TimerMode.TIMER -> "Start Timer Mode"
                        TimerMode.BREAK -> "Start Break"
                    },
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(p.cardBg)
                    .border(1.dp, p.border, CircleShape)
                    .clickable { showAudioModal = true },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (state.soundEnabled) Icons.Rounded.MusicNote else Icons.Rounded.VolumeOff,
                    contentDescription = "Focus Audio",
                    tint = if (state.soundEnabled && state.ambientSound != AmbientSound.OFF) p.accent else p.textMuted
                )
            }
        }

        // 25 / 50 / 120 min Presets (hidden in Timer Mode)
        if (selectedMode != TimerMode.TIMER) {
            val presets = if (selectedMode == TimerMode.BREAK) listOf(5, 10, 15, 20) else listOf(25, 50, 120)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                presets.forEach { mins ->
                    val act = if (selectedMode == TimerMode.BREAK) breakMinutes == mins else focusMinutes == mins
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(50))
                            .background(if (act) p.accent.copy(alpha = 0.22f) else p.cardBg)
                            .border(1.dp, if (act) p.accent else p.border, RoundedCornerShape(50))
                            .clickable {
                                if (selectedMode == TimerMode.BREAK) {
                                    breakMinutes = mins
                                    onBreakMinutesChanged(mins)
                                } else {
                                    focusMinutes = mins
                                    onFocusMinutesChanged(mins)
                                }
                            }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("$mins min", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = if (act) p.accent else p.textPrimary)
                    }
                }
            }
        }

        // Auto-Pomodoro card (Focus <-> Break with 5/10/15m break selector)
        GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Auto-Pomodoro (Focus ↔ Break)", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = p.textPrimary)
                    Text("Automatically switch into a break after focus", fontSize = 11.sp, color = p.textMuted)
                }
                Switch(
                    checked = state.autoPomodoro,
                    onCheckedChange = onAutoPomodoroChanged,
                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = p.accent)
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Break:", fontSize = 11.5.sp, color = p.textMuted, fontWeight = FontWeight.SemiBold)
                listOf(5, 10, 15).forEach { b ->
                    val sel = breakMinutes == b
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (sel) p.accent.copy(alpha = 0.22f) else p.cardAlt)
                            .border(1.dp, if (sel) p.accent else p.border, RoundedCornerShape(50))
                            .clickable { breakMinutes = b; onBreakMinutesChanged(b) }
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text("${b}m", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = if (sel) p.accent else p.textPrimary)
                    }
                }
            }
        }
            }
        }

        Spacer(Modifier.height(16.dp))
    }

    // Subject modals
    if (showAddSubjectModal) {
        SubjectColorModal(
            title = "Add Subject",
            onSave = { n, c -> onAddSubject(n, c) },
            onDismiss = { showAddSubjectModal = false }
        )
    }
    editingSubject?.let { s ->
        SubjectColorModal(
            title = "Edit Subject",
            initialName = s.name,
            initialColor = s.colorHex,
            onSave = { n, c -> onUpdateSubject(s.id, n, c) },
            onDismiss = { editingSubject = null }
        )
    }

    if (showTaskSheet) {
        FocusTaskPickerSheet(
            state = state,
            onSelectTask = onSelectTask,
            onQuickAddTask = onQuickAddTask,
            onDismiss = { showTaskSheet = false }
        )
    }

    if (showAudioModal) {
        FocusAudioModal(
            state = state,
            onSelectAmbient = onSelectAmbient,
            onChangeVolume = onChangeVolume,
            onSelectChime = onSelectChime,
            onUnlockSound = onUnlockSound,
            onDismiss = { showAudioModal = false }
        )
    }

    // Fullscreen Focus Overlay
    AnimatedVisibility(visible = sessionActive, enter = fadeIn(), exit = fadeOut()) {
        val tr = rememberInfiniteTransition(label = "fsAura")
        val auraAlpha by tr.animateFloat(0.16f, 0.34f, infiniteRepeatable(tween(3800, easing = LinearEasing), RepeatMode.Reverse), label = "aA")
        val secs = if (timer.mode == TimerMode.TIMER) timer.elapsedSeconds else timer.remainingSeconds
        val progress = if (timer.mode == TimerMode.TIMER) {
            (timer.elapsedSeconds / (3f * 3600f)).coerceIn(0f, 1f)
        } else {
            (timer.elapsedSeconds.toFloat() / timer.totalSeconds.coerceAtLeast(1)).coerceIn(0f, 1f)
        }
        val inGrace = timer.elapsedSeconds < 15

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        listOf(p.accent.copy(alpha = auraAlpha), Color(0xFF040914), Color(0xFF020612))
                    )
                )
                .padding(22.dp)
        ) {
            // Top bar: Sound toggle + Audio picker
            Row(
                modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.08f))
                        .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(50))
                        .clickable { onToggleSound() }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(if (state.soundEnabled) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff, null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Text(if (state.soundEnabled) "Sound ON" else "Sound OFF", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }

                // Clean sound picker button (replaces old broken markup above #fs-sound-pick-btn)
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.08f))
                        .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(50))
                        .clickable { showAudioModal = true }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(Icons.Rounded.MusicNote, null, tint = p.accent, modifier = Modifier.size(16.dp))
                    Text(state.ambientSound.label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            // Center dial
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (inGrace) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xFF10B981).copy(alpha = 0.22f))
                            .border(1.dp, Color(0xFF10B981).copy(alpha = 0.6f), RoundedCornerShape(50))
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    ) {
                        Text("15s grace period (${15 - timer.elapsedSeconds}s left)", color = Color(0xFF6EE7B7), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Text(
                    text = activeTask?.title ?: activeSubject?.name ?: timer.mode.label,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                ClockDial(
                    style = state.clockStyle,
                    mode = timer.mode,
                    progress = progress,
                    timeText = TimerService.formatMmSs(secs),
                    subtitle = if (timer.isPaused) "Paused" else if (timer.mode == TimerMode.BREAK) "Resting..." else "Deep Focus",
                    isRunning = timer.isRunning,
                    dragEnabled = false,
                    maxMinutes = 180,
                    tiltX = tiltX,
                    tiltY = tiltY,
                    tiltEnabled = state.clockTiltEnabled,
                    onMinutesDragged = {},
                    dialSize = 278.dp
                )
            }

            // Bottom controls
            Row(
                modifier = Modifier.fillMaxWidth().align(Alignment.BottomCenter).padding(bottom = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CornerSpreadPill(
                    onClick = { if (timer.isPaused) onResumeTimer() else onPauseTimer() },
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 15.dp)
                ) {
                    Icon(if (timer.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause, null, tint = Color.White)
                    Spacer(Modifier.width(6.dp))
                    Text(if (timer.isPaused) "Resume" else "Pause", color = Color.White, fontWeight = FontWeight.Bold)
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFFEF4444).copy(alpha = 0.22f))
                        .border(1.dp, Color(0xFFEF4444).copy(alpha = 0.65f), RoundedCornerShape(50))
                        .clickable {
                            if (inGrace) onStopTimer(false) else showExitConfirm = true
                        }
                        .padding(horizontal = 22.dp, vertical = 15.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.Stop, null, tint = Color(0xFFFCA5A5))
                    Text("End Session", color = Color(0xFFFCA5A5), fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    // Concerned Robot Exit Confirm Dialog
    if (showExitConfirm) {
        Dialog(onDismissRequest = { showExitConfirm = false }, properties = DialogProperties(usePlatformDefaultWidth = true)) {
            GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(20.dp)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    StudyBuddyRobotCanvas(
                        goalProgress = state.dailyGoalProgress, level = state.level,
                        todayMinutes = state.todayMinutes, streak = state.currentStreak,
                        skin = state.buddySkin, mood = BuddyMood.CONCERNED,
                        accent = p.accent, accent2 = p.accent2,
                        modifier = Modifier.size(80.dp)
                    )
                    Text("End session early?", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = p.textPrimary)
                    Text(
                        text = if (timer.mode == TimerMode.TIMER && timer.elapsedSeconds >= 600)
                            "You studied ${timer.elapsedSeconds / 60}m! Stopping now will save your session."
                        else "Sessions under 10 minutes won't earn full focus XP. Sure you want to leave?",
                        fontSize = 12.5.sp, color = p.textMuted, textAlign = TextAlign.Center
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CornerSpreadPill(
                            onClick = { showExitConfirm = false },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 12.dp)
                        ) { Text("Keep Focusing", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp) }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color(0xFFEF4444).copy(alpha = 0.22f))
                                .border(1.dp, Color(0xFFEF4444).copy(alpha = 0.55f), RoundedCornerShape(50))
                                .clickable { showExitConfirm = false; onStopTimer(true) }
                                .padding(horizontal = 18.dp, vertical = 12.dp)
                        ) { Text("End", color = Color(0xFFFCA5A5), fontWeight = FontWeight.Bold) }
                    }
                }
            }
        }
    }
}

@Composable
private fun KpiTile(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    val p = LocalStudyPalette.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (p.isDark) Color(0x8A020617) else Color(0xDCEEF2F7))
            .border(BorderStroke(1.dp, p.border), RoundedCornerShape(16.dp))
            .padding(horizontal = 8.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, fontSize = 10.sp, color = p.textMuted, maxLines = 1)
        Spacer(Modifier.height(2.dp))
        Text(value, fontSize = 16.5.sp, fontWeight = FontWeight.Bold, color = color, maxLines = 1)
    }
}

@Composable
private fun SubjectPill(label: String, color: Color, selected: Boolean, onClick: () -> Unit) {
    val p = LocalStudyPalette.current
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) color.copy(alpha = 0.24f) else p.cardBg)
            .border(1.dp, if (selected) color else p.border, RoundedCornerShape(50))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = p.textPrimary)
    }
}
