package com.mayank.studyflow.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.mayank.studyflow.audio.SoundEngine
import com.mayank.studyflow.data.AmbientSound
import com.mayank.studyflow.data.AppState
import com.mayank.studyflow.data.ChimeSound
import com.mayank.studyflow.data.TimerMode
import com.mayank.studyflow.service.ActiveTimerSnapshot
import com.mayank.studyflow.ui.components.StudyFlowClockDial
import com.mayank.studyflow.ui.theme.LocalStudyFlowColors
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FocusScreen(
    state: AppState,
    timer: ActiveTimerSnapshot,
    selectedMode: TimerMode,
    draftMinutes: Int,
    onModeSelected: (TimerMode) -> Unit,
    onMinutesChanged: (Int) -> Unit,
    onSelectTask: (String?) -> Unit,
    onToggleAutoPomodoro: (Boolean) -> Unit,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onEnd: (recordTimerMode: Boolean) -> Unit,
    onToggleSound: () -> Unit,
    onPickAmbient: (AmbientSound) -> Unit,
    onPickChime: (ChimeSound) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalStudyFlowColors.current
    var showTaskPicker by remember { mutableStateOf(false) }
    var showSoundSheet by remember { mutableStateOf(false) }
    var showFullscreen by remember { mutableStateOf(false) }
    var showEndConfirm by remember { mutableStateOf(false) }

    val activeOrPaused = timer.isRunning || timer.isPaused
    val displaySeconds = remember(activeOrPaused, timer, selectedMode, draftMinutes) {
        when {
            activeOrPaused && timer.mode == TimerMode.TIMER -> timer.elapsedSeconds
            activeOrPaused -> timer.remainingSeconds
            selectedMode == TimerMode.TIMER -> 0
            else -> draftMinutes * 60
        }
    }
    val totalSeconds = if (activeOrPaused) timer.totalSeconds else draftMinutes * 60
    val effectiveMode = if (activeOrPaused) timer.mode else selectedMode
    val canDrag = !activeOrPaused && selectedMode != TimerMode.TIMER
    val selectedTask = remember(state.tasks, state.selectedTaskId) {
        state.tasks.firstOrNull { it.id == state.selectedTaskId }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top header with streak & XP pills
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "StudyFlow",
                    color = colors.textPrimary,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${state.todayMinutes} / ${state.dailyGoalMinutes} min today",
                    color = colors.textMuted,
                    fontSize = 12.sp
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0x28F97316))
                        .border(1.dp, Color(0x66FB923C), RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Whatshot,
                        contentDescription = "Streak",
                        tint = Color(0xFFFB923C),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "${state.currentStreak}d",
                        color = Color(0xFFFDBA74),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.accent.copy(alpha = 0.16f))
                        .border(1.dp, colors.accent.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "Lv ${state.level} • ${state.xp} XP",
                        color = colors.textPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        Spacer(Modifier.height(18.dp))

        // Mode Switcher Pills
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(colors.surface)
                .border(1.dp, colors.border, RoundedCornerShape(16.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            TimerMode.entries.forEach { mode ->
                val active = effectiveMode == mode
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (active) Brush.linearGradient(listOf(colors.accent, colors.accentSecondary))
                            else Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
                        )
                        .clickable(enabled = !activeOrPaused) { onModeSelected(mode) }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = mode.label,
                        color = if (active) Color.White else colors.textMuted,
                        fontSize = 13.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }

        Spacer(Modifier.height(22.dp))

        // Crisp circular dial with zero-lag drag handle
        StudyFlowClockDial(
            clockStyle = state.clockStyle,
            mode = effectiveMode,
            totalSeconds = totalSeconds,
            displaySeconds = displaySeconds,
            isRunning = timer.isRunning,
            isPaused = timer.isPaused,
            canDrag = canDrag,
            onMinutesDragged = onMinutesChanged,
            dialSize = 276.dp
        )

        Spacer(Modifier.height(14.dp))

        // Quick Duration Pills (hidden in Timer Mode as requested)
        AnimatedVisibility(visible = effectiveMode != TimerMode.TIMER && !activeOrPaused) {
            val presets = if (effectiveMode == TimerMode.BREAK) listOf(5, 10, 15) else listOf(25, 50, 120)
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                presets.forEach { mins ->
                    val selected = draftMinutes == mins
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(
                                if (selected) colors.accent.copy(alpha = 0.24f) else colors.surface
                            )
                            .border(
                                1.dp,
                                if (selected) colors.accent else colors.border,
                                RoundedCornerShape(999.dp)
                            )
                            .clickable { onMinutesChanged(mins) }
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "$mins min",
                            color = if (selected) colors.textPrimary else colors.textMuted,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(18.dp))

        // Primary Controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!activeOrPaused) {
                Button(
                    onClick = {
                        onStart()
                        showFullscreen = true
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp),
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
                    contentPadding = PaddingValues(horizontal = 24.dp)
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Start ${effectiveMode.label}", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }
            } else {
                Button(
                    onClick = { if (timer.isRunning) onPause() else onResume() },
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp),
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent)
                ) {
                    Icon(
                        if (timer.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = null
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (timer.isRunning) "Pause" else "Resume", fontWeight = FontWeight.Bold)
                }
                IconButton(
                    onClick = { showEndConfirm = true },
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(colors.surface)
                        .border(1.dp, Color(0x66EF4444), CircleShape)
                ) {
                    Icon(Icons.Rounded.Stop, contentDescription = "End Session", tint = Color(0xFFF87171))
                }
            }
            IconButton(
                onClick = { showFullscreen = true },
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(colors.surface)
                    .border(1.dp, colors.border, CircleShape)
            ) {
                Icon(Icons.Rounded.Fullscreen, contentDescription = "Fullscreen Focus", tint = colors.textPrimary)
            }
        }

        Spacer(Modifier.height(16.dp))

        // Focus Task Selector & Quick Sound Picker Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(colors.surface)
                .border(1.dp, colors.border, RoundedCornerShape(20.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.surfaceVariant)
                    .clickable { showTaskPicker = true }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Focus Task", color = colors.textMuted, fontSize = 11.sp)
                    Text(
                        text = selectedTask?.title ?: "Free Focus (tap to link a task)",
                        color = colors.textPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text("Pick", color = colors.accent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { showSoundSheet = true }) {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text("Sound & Chime", color = colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = "${state.ambientSound.emoji} ${state.ambientSound.label} • ${state.chimeSound.label}",
                            color = colors.textMuted,
                            fontSize = 11.sp
                        )
                    }
                }
                IconButton(onClick = onToggleSound) {
                    Icon(
                        imageVector = if (state.soundEnabled) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                        contentDescription = "Toggle sound",
                        tint = if (state.soundEnabled) colors.accent else colors.textMuted
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Auto-Pomodoro", color = colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Text("Auto-switch between Focus & Break", color = colors.textMuted, fontSize = 11.sp)
                }
                Switch(
                    checked = state.autoPomodoro,
                    onCheckedChange = onToggleAutoPomodoro,
                    colors = SwitchDefaults.colors(checkedTrackColor = colors.accent)
                )
            }
        }

        Spacer(Modifier.height(100.dp))
    }

    // Focus Task Picker Dialog
    if (showTaskPicker) {
        AlertDialog(
            onDismissRequest = { showTaskPicker = false },
            containerColor = colors.surface,
            title = { Text("Select Focus Task", color = colors.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.surfaceVariant)
                            .clickable {
                                onSelectTask(null)
                                showTaskPicker = false
                            }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Free Focus (no task linked)", color = colors.textPrimary, fontSize = 14.sp)
                    }
                    state.tasks.filter { !it.completed }.forEach { task ->
                        val isSelected = task.id == state.selectedTaskId
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (isSelected) colors.accent.copy(alpha = 0.2f) else colors.surfaceVariant
                                )
                                .clickable {
                                    onSelectTask(task.id)
                                    if (!activeOrPaused && selectedMode == TimerMode.FOCUS) {
                                        onMinutesChanged(task.targetMinutes)
                                    }
                                    showTaskPicker = false
                                }
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                task.title,
                                color = colors.textPrimary,
                                fontSize = 14.sp,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text("${task.targetMinutes}m", color = colors.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            if (isSelected) {
                                Spacer(Modifier.width(6.dp))
                                Icon(Icons.Rounded.CheckCircle, null, tint = colors.accent, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                    if (state.tasks.none { !it.completed }) {
                        Text(
                            "No pending tasks yet — add one in the Tasks tab.",
                            color = colors.textMuted,
                            fontSize = 12.sp
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showTaskPicker = false }) {
                    Text("Close", color = colors.accent)
                }
            }
        )
    }

    // Sound & Chime Picker Bottom Sheet (all 6 ambient sounds + 5 chimes)
    if (showSoundSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showSoundSheet = false },
            sheetState = sheetState,
            containerColor = colors.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Sound & Chime Picker", color = colors.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    TextButton(onClick = onToggleSound) {
                        Text(if (state.soundEnabled) "Sound: ON" else "Sound: OFF", color = colors.accent)
                    }
                }
                Text("Ambient Background", color = colors.textMuted, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp, bottom = 8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AmbientSound.entries.forEach { sound ->
                        val active = state.ambientSound == sound
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (active) colors.accent else colors.surfaceVariant)
                                .clickable {
                                    onPickAmbient(sound)
                                    if (state.soundEnabled && sound != AmbientSound.OFF) {
                                        SoundEngine.startAmbient(sound)
                                    } else {
                                        SoundEngine.stopAmbient()
                                    }
                                }
                                .padding(horizontal = 14.dp, vertical = 9.dp)
                        ) {
                            Text(
                                text = "${sound.emoji} ${sound.label}",
                                color = if (active) Color.White else colors.textPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                Text("Session-End Chime (tap to preview)", color = colors.textMuted, fontSize = 12.sp, modifier = Modifier.padding(top = 18.dp, bottom = 8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ChimeSound.entries.forEach { chime ->
                        val active = state.chimeSound == chime
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (active) colors.accent else colors.surfaceVariant)
                                .clickable {
                                    onPickChime(chime)
                                    SoundEngine.playChime(chime)
                                }
                                .padding(horizontal = 14.dp, vertical = 9.dp)
                        ) {
                            Text(
                                text = "${chime.emoji} ${chime.label}",
                                color = if (active) Color.White else colors.textPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
                Spacer(Modifier.height(28.dp))
            }
        }
    }

    // End Session 15s Grace Confirm Dialog
    if (showEndConfirm) {
        var graceSeconds by remember { mutableIntStateOf(15) }
        LaunchedEffect(showEndConfirm) {
            while (graceSeconds > 0) {
                delay(1000L)
                graceSeconds--
            }
        }
        val willCount = effectiveMode == TimerMode.TIMER && timer.elapsedSeconds >= 600
        AlertDialog(
            onDismissRequest = { showEndConfirm = false },
            containerColor = colors.surface,
            title = { Text("End ${effectiveMode.label} Session?", color = colors.textPrimary) },
            text = {
                Text(
                    text = if (willCount) {
                        "You've studied ${timer.elapsedSeconds / 60} min — ending now will save it to your stats!"
                    } else {
                        "Ended early — sessions under 10 min won't count. Keep going! (Auto-dismisses in ${graceSeconds}s)"
                    },
                    color = colors.textMuted,
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showEndConfirm = false
                        showFullscreen = false
                        onEnd(willCount)
                    }
                ) {
                    Text(if (willCount) "Finish & Save" else "End Session", color = Color(0xFFF87171))
                }
            },
            dismissButton = {
                TextButton(onClick = { showEndConfirm = false }) {
                    Text("Keep Focusing", color = colors.accent)
                }
            }
        )
    }

    // Fullscreen Distraction-Free Focus Mode
    if (showFullscreen) {
        Dialog(
            onDismissRequest = { showFullscreen = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(listOf(colors.bgTop, colors.bgBottom))
                    )
                    .padding(24.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = selectedTask?.title ?: effectiveMode.label,
                        color = colors.textPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        IconButton(onClick = onToggleSound) {
                            Icon(
                                if (state.soundEnabled) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                                contentDescription = "Sound On/Off",
                                tint = if (state.soundEnabled) colors.accent else colors.textMuted
                            )
                        }
                        IconButton(onClick = { showSoundSheet = true }) {
                            Icon(
                                Icons.Rounded.MusicNote,
                                contentDescription = "Sound & Chime Picker",
                                tint = colors.textPrimary
                            )
                        }
                        TextButton(onClick = { showFullscreen = false }) {
                            Text("Exit", color = colors.textMuted)
                        }
                    }
                }

                Box(modifier = Modifier.align(Alignment.Center)) {
                    StudyFlowClockDial(
                        clockStyle = state.clockStyle,
                        mode = effectiveMode,
                        totalSeconds = totalSeconds,
                        displaySeconds = displaySeconds,
                        isRunning = timer.isRunning,
                        isPaused = timer.isPaused,
                        canDrag = canDrag,
                        onMinutesDragged = onMinutesChanged,
                        dialSize = 310.dp
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = {
                            if (!activeOrPaused) onStart()
                            else if (timer.isRunning) onPause()
                            else onResume()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp),
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accent)
                    ) {
                        Icon(
                            if (timer.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = null
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (!activeOrPaused) "Start" else if (timer.isRunning) "Pause" else "Resume",
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (activeOrPaused) {
                        Button(
                            onClick = { showEndConfirm = true },
                            modifier = Modifier.height(54.dp),
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0x33EF4444),
                                contentColor = Color(0xFFFCA5A5)
                            )
                        ) {
                            Icon(Icons.Rounded.Stop, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("End")
                        }
                    }
                }
            }
        }
    }
}
