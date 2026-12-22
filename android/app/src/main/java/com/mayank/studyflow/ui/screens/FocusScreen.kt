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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.mayank.studyflow.data.SUBJECT_COLOR_PRESETS
import com.mayank.studyflow.data.TimerMode
import com.mayank.studyflow.service.ActiveTimerSnapshot
import com.mayank.studyflow.ui.components.StudyFlowClockDial
import com.mayank.studyflow.ui.theme.AuroraPeaksBackground
import com.mayank.studyflow.ui.theme.CornerSpreadPill
import com.mayank.studyflow.ui.theme.LocalStudyFlowColors
import kotlinx.coroutines.delay

/**
 * Exact original StudyFlow Timer Screen layout & order:
 * 1. Top summary pills: Today's focus time, current Streak, Daily Goal %
 * 2. Mode switcher: Focus / Timer Mode / Break (Xm)
 * 3. Subject Selector row (+ Add & edit pencil buttons, NO hardcoded defaults)
 * 4. Crisp thin Classic Clock Dial (adapting to all 6 Clock Styles & 5 Clock Fonts)
 * 5. Focus Task card (+ Manage Tasks, tap to pick task)
 * 6. Large Start Focus corner-spread pill button (+ Fullscreen & Sound toggles)
 * 7. Quick Duration pills: 25 min / 50 min / 120 min (hidden in Timer Mode)
 * 8. Auto-Pomodoro (Focus <-> Break) card with Break duration picker (5/10/15/20m)
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FocusScreen(
    state: AppState,
    timer: ActiveTimerSnapshot,
    selectedMode: TimerMode,
    draftMinutes: Int,
    onModeSelected: (TimerMode) -> Unit,
    onMinutesChanged: (Int) -> Unit,
    onSelectSubject: (String?) -> Unit,
    onAddSubject: (String, Long) -> Unit,
    onRenameSubject: (String, String, Long) -> Unit,
    onDeleteSubject: (String) -> Unit,
    onSelectTask: (String?) -> Unit,
    onManageTasksClick: () -> Unit,
    onToggleAutoPomodoro: (Boolean) -> Unit,
    onChangeDefaultBreak: (Int) -> Unit,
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
    var showAddSubject by remember { mutableStateOf(false) }
    var showEditSubjects by remember { mutableStateOf(false) }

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
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 1. Top summary pills: Today's focus time, current Streak, and Daily Goal %
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SummaryPill(
                label = "Today",
                value = "${state.todayMinutes}m",
                accent = colors.accent,
                modifier = Modifier.weight(1f)
            )
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0x28F97316))
                    .border(1.dp, Color(0x66FB923C), RoundedCornerShape(14.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Rounded.Whatshot, contentDescription = "Streak", tint = Color(0xFFFB923C), modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("${state.currentStreak}d", color = Color(0xFFFDBA74), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Text(" streak", color = Color(0xFFFDBA74).copy(alpha = 0.8f), fontSize = 11.sp)
            }
            SummaryPill(
                label = "Goal",
                value = "${state.dailyGoalPercent}%",
                accent = colors.accentSecondary,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(12.dp))

        // 2. Mode Switcher: Focus / Timer Mode / Break (Xm)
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
                val lbl = if (mode == TimerMode.BREAK) "Break (${state.defaultBreakMinutes}m)" else mode.label
                CornerSpreadPill(
                    isPrimary = active,
                    isSelected = false,
                    cornerRadius = 12.dp,
                    enabled = !activeOrPaused,
                    onClick = { onModeSelected(mode) },
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                ) {
                    Text(
                        text = lbl,
                        color = if (active) Color.White else colors.textMuted,
                        fontSize = 12.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // 3. Subject Selector Row (+ Add & edit pencil, NO hardcoded defaults)
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            item(key = "sub_all") {
                val active = state.selectedSubjectId == null
                CornerSpreadPill(
                    isSelected = active,
                    onClick = { onSelectSubject(null) },
                    modifier = Modifier.height(34.dp)
                ) {
                    Text(
                        text = "General",
                        color = if (active) (if (colors.isLight) colors.textPrimary else Color.White) else colors.textMuted,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                }
            }
            items(state.subjects, key = { it.id }) { sub ->
                val active = state.selectedSubjectId == sub.id
                CornerSpreadPill(
                    isSelected = active,
                    onClick = { onSelectSubject(if (active) null else sub.id) },
                    modifier = Modifier.height(34.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(Color(sub.colorHex)))
                        Text(
                            text = sub.name,
                            color = colors.textPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
            item(key = "sub_add") {
                CornerSpreadPill(
                    onClick = { showAddSubject = true },
                    modifier = Modifier.height(34.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(Icons.Rounded.Add, null, tint = colors.accent, modifier = Modifier.size(14.dp))
                        Text("Add", color = colors.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            if (state.subjects.isNotEmpty()) {
                item(key = "sub_edit") {
                    CornerSpreadPill(
                        onClick = { showEditSubjects = true },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit Subjects", tint = colors.textMuted, modifier = Modifier.size(15.dp))
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // 4. Crisp thin Classic Clock Dial (adapts across all 6 styles & 5 fonts)
        StudyFlowClockDial(
            clockStyle = state.clockStyle,
            clockFont = state.clockFont,
            mode = effectiveMode,
            totalSeconds = totalSeconds,
            displaySeconds = displaySeconds,
            isRunning = timer.isRunning,
            isPaused = timer.isPaused,
            canDrag = canDrag,
            onMinutesDragged = onMinutesChanged,
            dialSize = 272.dp
        )

        Spacer(Modifier.height(12.dp))

        // 5. Focus Task Card (+ Manage Tasks, tap to pick/link task)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(colors.surface)
                .border(1.dp, colors.border, RoundedCornerShape(18.dp))
                .clickable { showTaskPicker = true }
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Focus Task", color = colors.textMuted, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                Text(
                    text = selectedTask?.title ?: "Tap to link a task",
                    color = colors.textPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            CornerSpreadPill(
                onClick = onManageTasksClick,
                modifier = Modifier.height(32.dp)
            ) {
                Text(
                    text = "+ Manage Tasks",
                    color = colors.accent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp)
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        // 6. Start Focus Button (large corner-spread pill) + Fullscreen & Sound
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!activeOrPaused) {
                CornerSpreadPill(
                    isPrimary = true,
                    onClick = {
                        onStart()
                        showFullscreen = true
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (effectiveMode == TimerMode.BREAK) "Start Break" else "Start Focus",
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            } else {
                CornerSpreadPill(
                    isPrimary = true,
                    onClick = { if (timer.isRunning) onPause() else onResume() },
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            if (timer.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            null,
                            tint = Color.White
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(if (timer.isRunning) "Pause" else "Resume", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
                CornerSpreadPill(
                    onClick = { showEndConfirm = true },
                    modifier = Modifier.size(52.dp)
                ) {
                    Icon(Icons.Rounded.Stop, contentDescription = "End", tint = Color(0xFFF87171))
                }
            }
            CornerSpreadPill(
                onClick = { showSoundSheet = true },
                modifier = Modifier.size(52.dp)
            ) {
                Icon(
                    if (state.soundEnabled) Icons.Rounded.MusicNote else Icons.Rounded.VolumeOff,
                    contentDescription = "Sound & Chime",
                    tint = if (state.soundEnabled) colors.accent else colors.textMuted
                )
            }
            CornerSpreadPill(
                onClick = { showFullscreen = true },
                modifier = Modifier.size(52.dp)
            ) {
                Icon(Icons.Rounded.Fullscreen, contentDescription = "Fullscreen", tint = colors.textPrimary)
            }
        }

        Spacer(Modifier.height(12.dp))

        // 7. Quick Duration Pills: 25 min / 50 min / 120 min (hidden in Timer Mode)
        AnimatedVisibility(visible = effectiveMode != TimerMode.TIMER && !activeOrPaused) {
            val presets = if (effectiveMode == TimerMode.BREAK) listOf(5, 10, 15, 20) else listOf(25, 50, 120)
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                presets.forEach { mins ->
                    val selected = draftMinutes == mins
                    CornerSpreadPill(
                        isSelected = selected,
                        onClick = { onMinutesChanged(mins) },
                        modifier = Modifier.height(36.dp)
                    ) {
                        Text(
                            text = "$mins min",
                            color = if (selected) (if (colors.isLight) colors.textPrimary else Color.White) else colors.textMuted,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // 8. Auto-Pomodoro (Focus <-> Break) Card with Break duration picker (5/10/15/20m)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(colors.surface)
                .border(1.dp, colors.border, RoundedCornerShape(18.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Auto-Pomodoro (Focus ↔ Break)",
                        color = colors.textPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        "Automatically queue your next break & focus cycle",
                        color = colors.textMuted,
                        fontSize = 11.sp
                    )
                }
                Switch(
                    checked = state.autoPomodoro,
                    onCheckedChange = onToggleAutoPomodoro,
                    colors = SwitchDefaults.colors(checkedTrackColor = colors.accent)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Break Duration", color = colors.textMuted, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(5, 10, 15, 20).forEach { b ->
                        val picked = state.defaultBreakMinutes == b
                        CornerSpreadPill(
                            isSelected = picked,
                            onClick = {
                                onChangeDefaultBreak(b)
                                if (!activeOrPaused && selectedMode == TimerMode.BREAK) {
                                    onMinutesChanged(b)
                                }
                            },
                            modifier = Modifier.height(30.dp)
                        ) {
                            Text(
                                text = "${b}m",
                                color = colors.textPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(104.dp))
    }

    // Add Subject Dialog
    if (showAddSubject) {
        var name by remember { mutableStateOf("") }
        var hex by remember { mutableLongStateOf(SUBJECT_COLOR_PRESETS.first()) }
        AlertDialog(
            onDismissRequest = { showAddSubject = false },
            containerColor = colors.surface,
            title = { Text("Add Subject", color = colors.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        placeholder = { Text("Subject name...", color = colors.textMuted) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.accent,
                            unfocusedBorderColor = colors.border,
                            focusedTextColor = colors.textPrimary,
                            unfocusedTextColor = colors.textPrimary
                        )
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SUBJECT_COLOR_PRESETS.forEach { preset ->
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(Color(preset))
                                    .border(if (hex == preset) 2.5.dp else 0.dp, Color.White, CircleShape)
                                    .clickable { hex = preset }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (name.isNotBlank()) {
                        onAddSubject(name, hex)
                        showAddSubject = false
                    }
                }) { Text("Save", color = colors.accent, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showAddSubject = false }) { Text("Cancel", color = colors.textMuted) }
            }
        )
    }

    // Manage / Edit Subjects Dialog
    if (showEditSubjects) {
        AlertDialog(
            onDismissRequest = { showEditSubjects = false },
            containerColor = colors.surface,
            title = { Text("Edit Subjects", color = colors.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.subjects.forEach { sub ->
                        var editingName by remember(sub.id) { mutableStateOf(sub.name) }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(Modifier.size(12.dp).clip(CircleShape).background(Color(sub.colorHex)))
                            OutlinedTextField(
                                value = editingName,
                                onValueChange = { editingName = it },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = colors.accent,
                                    unfocusedBorderColor = colors.border,
                                    focusedTextColor = colors.textPrimary,
                                    unfocusedTextColor = colors.textPrimary
                                )
                            )
                            IconButton(onClick = {
                                if (editingName.isNotBlank()) onRenameSubject(sub.id, editingName, sub.colorHex)
                            }) { Icon(Icons.Rounded.CheckCircle, null, tint = colors.accent) }
                            IconButton(onClick = { onDeleteSubject(sub.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, null, tint = Color(0xFFF87171))
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showEditSubjects = false }) { Text("Done", color = colors.accent) }
            }
        )
    }

    // Task Picker Dialog
    if (showTaskPicker) {
        AlertDialog(
            onDismissRequest = { showTaskPicker = false },
            containerColor = colors.surface,
            title = { Text("Link Focus Task", color = colors.textPrimary) },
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
                            .padding(12.dp)
                    ) { Text("Free Focus (no task)", color = colors.textPrimary, fontSize = 14.sp) }
                    state.tasks.filter { !it.completed }.forEach { task ->
                        val picked = task.id == state.selectedTaskId
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (picked) colors.accent.copy(alpha = 0.22f) else colors.surfaceVariant)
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
                            Text(task.title, color = colors.textPrimary, fontSize = 14.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${task.targetMinutes}m", color = colors.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    if (state.tasks.none { !it.completed }) {
                        Text("No pending tasks yet — tap + Manage Tasks to add some.", color = colors.textMuted, fontSize = 12.sp)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showTaskPicker = false }) { Text("Close", color = colors.accent) }
            }
        )
    }

    // Sound & Chime Picker Bottom Sheet (6 ambient sounds + 5 chimes)
    if (showSoundSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(onDismissRequest = { showSoundSheet = false }, sheetState = sheetState, containerColor = colors.surface) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Sound & Chime Picker", color = colors.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    TextButton(onClick = onToggleSound) {
                        Text(if (state.soundEnabled) "Sound: ON" else "Sound: OFF", color = colors.accent)
                    }
                }
                Text("Ambient Background (offline synthesized)", color = colors.textMuted, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp, bottom = 8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AmbientSound.entries.forEach { sound ->
                        val active = state.ambientSound == sound
                        CornerSpreadPill(
                            isPrimary = active,
                            onClick = {
                                onPickAmbient(sound)
                                if (state.soundEnabled && sound != AmbientSound.OFF) SoundEngine.startAmbient(sound)
                                else SoundEngine.stopAmbient()
                            },
                            modifier = Modifier.height(36.dp)
                        ) {
                            Text(
                                "${sound.emoji} ${sound.label}",
                                color = if (active) Color.White else colors.textPrimary,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            )
                        }
                    }
                }
                Text("Session-End Chime (tap to preview)", color = colors.textMuted, fontSize = 12.sp, modifier = Modifier.padding(top = 16.dp, bottom = 8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChimeSound.entries.forEach { chime ->
                        val active = state.chimeSound == chime
                        CornerSpreadPill(
                            isPrimary = active,
                            onClick = {
                                onPickChime(chime)
                                SoundEngine.playChime(chime)
                            },
                            modifier = Modifier.height(36.dp)
                        ) {
                            Text(
                                "${chime.emoji} ${chime.label}",
                                color = if (active) Color.White else colors.textPrimary,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(28.dp))
            }
        }
    }

    // End Session 15s Grace Confirm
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
                    if (willCount) "You've studied ${timer.elapsedSeconds / 60} min — finishing now saves it to Insights!"
                    else "Sessions under 10 min won't count. Stay locked in! (Grace: ${graceSeconds}s)",
                    color = colors.textMuted,
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showEndConfirm = false
                    showFullscreen = false
                    onEnd(willCount)
                }) { Text(if (willCount) "Finish & Save" else "End Session", color = Color(0xFFF87171)) }
            },
            dismissButton = {
                TextButton(onClick = { showEndConfirm = false }) { Text("Keep Focusing", color = colors.accent) }
            }
        )
    }

    // Fullscreen Focus Mode (Aurora Peaks backdrop + quick Sound ON/OFF + Sound & Chime Picker)
    if (showFullscreen) {
        Dialog(onDismissRequest = { showFullscreen = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Box(modifier = Modifier.fillMaxSize()) {
                AuroraPeaksBackground()
                Column(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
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
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            IconButton(onClick = onToggleSound) {
                                Icon(
                                    if (state.soundEnabled) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                                    contentDescription = "Sound On/Off",
                                    tint = if (state.soundEnabled) colors.accent else colors.textMuted
                                )
                            }
                            IconButton(onClick = { showSoundSheet = true }) {
                                Icon(Icons.Rounded.MusicNote, contentDescription = "Sound Picker", tint = colors.textPrimary)
                            }
                            TextButton(onClick = { showFullscreen = false }) {
                                Text("Exit", color = colors.textMuted)
                            }
                        }
                    }

                    StudyFlowClockDial(
                        clockStyle = state.clockStyle,
                        clockFont = state.clockFont,
                        mode = effectiveMode,
                        totalSeconds = totalSeconds,
                        displaySeconds = displaySeconds,
                        isRunning = timer.isRunning,
                        isPaused = timer.isPaused,
                        canDrag = canDrag,
                        onMinutesDragged = onMinutesChanged,
                        dialSize = 310.dp
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 18.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CornerSpreadPill(
                            isPrimary = true,
                            onClick = {
                                if (!activeOrPaused) onStart()
                                else if (timer.isRunning) onPause()
                                else onResume()
                            },
                            modifier = Modifier.weight(1f).height(54.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(if (timer.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null, tint = Color.White)
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    if (!activeOrPaused) "Start" else if (timer.isRunning) "Pause" else "Resume",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        if (activeOrPaused) {
                            CornerSpreadPill(
                                onClick = { showEndConfirm = true },
                                modifier = Modifier.height(54.dp).padding(horizontal = 2.dp)
                            ) {
                                Row(modifier = Modifier.padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Stop, null, tint = Color(0xFFF87171))
                                    Spacer(Modifier.width(4.dp))
                                    Text("End", color = Color(0xFFFCA5A5), fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryPill(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    val colors = LocalStudyFlowColors.current
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(colors.surface)
            .border(1.dp, accent.copy(alpha = 0.42f), RoundedCornerShape(14.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(value, color = colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.width(4.dp))
        Text(label, color = colors.textMuted, fontSize = 11.sp)
    }
}
