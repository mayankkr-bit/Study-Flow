package com.mayank.studyflow.ui.screens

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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.mayank.studyflow.data.StudyFlowState
import com.mayank.studyflow.data.StudyTask
import com.mayank.studyflow.data.formatHoursMins
import com.mayank.studyflow.ui.theme.CornerSpreadPill
import com.mayank.studyflow.ui.theme.GlassCard
import com.mayank.studyflow.ui.theme.LocalStudyPalette

@Composable
fun TasksScreen(
    state: StudyFlowState,
    onScrollingChanged: (Boolean) -> Unit,
    onUpdateDailyGoal: (minutes: Int, title: String) -> Unit,
    onLog15Min: () -> Unit,
    onAddTask: (title: String, targetMin: Int, subjectId: String?, dueDateIso: String) -> Unit,
    onEditTask: (id: String, title: String, targetMin: Int, subjectId: String?, dueDateIso: String) -> Unit,
    onToggleTask: (String) -> Unit,
    onDeleteTask: (String) -> Unit,
    onFocusTask: (StudyTask) -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalStudyPalette.current
    val scroll = rememberScrollState()
    LaunchedEffect(scroll.isScrollInProgress) { onScrollingChanged(scroll.isScrollInProgress) }

    var showGoalDialog by remember { mutableStateOf(false) }
    var showTaskDialog by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<StudyTask?>(null) }

    val pct = (state.dailyGoalProgress * 100f).toInt().coerceIn(0, 999)

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Daily Study Goal Card
        GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = p.accent.copy(alpha = 0.45f)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("DAILY STUDY GOAL", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = p.accent, letterSpacing = 0.8.sp)
                    Text(state.goalTitle, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = p.textPrimary)
                }
                IconButton(onClick = { showGoalDialog = true }) {
                    Icon(Icons.Rounded.Edit, "Edit Goal", tint = p.textMuted, modifier = Modifier.size(18.dp))
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${formatHoursMins(state.todayMinutes)} / ${formatHoursMins(state.dailyGoalMinutes)}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = p.textPrimary)
                Text("$pct%", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = p.accent)
            }
            Spacer(Modifier.height(6.dp))
            Box(modifier = Modifier.fillMaxWidth().height(9.dp).clip(RoundedCornerShape(50)).background(p.textMuted.copy(alpha = 0.18f))) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(state.dailyGoalProgress.coerceAtLeast(0.02f))
                        .height(9.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Brush.horizontalGradient(listOf(p.accent, p.accent2)))
                )
            }
            Spacer(Modifier.height(10.dp))
            CornerSpreadPill(
                onClick = onLog15Min,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.Add, null, tint = Color.White, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Log 15 min", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
        }

        // Study To-Do List Header
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Study To-Do List (${state.tasks.count { !it.completed }} pending)", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = p.textPrimary)
            CornerSpreadPill(
                onClick = { editingTask = null; showTaskDialog = true },
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Icon(Icons.Rounded.Add, null, tint = Color.White, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("New Task", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }

        if (state.tasks.isEmpty()) {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("No tasks yet. Add your first study task to link it with the Focus timer!", fontSize = 13.sp, color = p.textMuted)
            }
        } else {
            state.tasks.forEach { task ->
                val subj = state.subjects.firstOrNull { it.id == task.subjectId }
                GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(12.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(if (task.completed) Color(0xFF10B981) else Color.Transparent)
                                .border(2.dp, if (task.completed) Color(0xFF10B981) else p.textMuted, CircleShape)
                                .clickable { onToggleTask(task.id) },
                            contentAlignment = Alignment.Center
                        ) {
                            if (task.completed) Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(15.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = task.title,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (task.completed) p.textMuted else p.textPrimary,
                                textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                if (subj != null) {
                                    Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(Color(subj.colorHex)))
                                    Text(subj.name, fontSize = 10.5.sp, color = p.textMuted)
                                }
                                Text("${task.loggedMinutes}/${task.targetMinutes}m", fontSize = 10.5.sp, color = p.accent, fontWeight = FontWeight.SemiBold)
                                if (task.dueDateIso.isNotBlank()) {
                                    Text("· ${task.dueDateIso}", fontSize = 10.5.sp, color = p.textMuted)
                                }
                            }
                        }
                        if (!task.completed) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(p.accent.copy(alpha = 0.16f))
                                    .clickable { onFocusTask(task) }
                                    .padding(horizontal = 9.dp, vertical = 6.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Icon(Icons.Rounded.PlayArrow, null, tint = p.accent, modifier = Modifier.size(14.dp))
                                    Text("Focus", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = p.accent)
                                }
                            }
                        }
                        IconButton(onClick = { editingTask = task; showTaskDialog = true }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Rounded.Edit, null, tint = p.textMuted, modifier = Modifier.size(15.dp))
                        }
                        IconButton(onClick = { onDeleteTask(task.id) }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Rounded.Delete, null, tint = Color(0xFFF43F5E), modifier = Modifier.size(15.dp))
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))
    }

    if (showGoalDialog) {
        var title by remember { mutableStateOf(state.goalTitle) }
        var mins by remember { mutableStateOf(state.dailyGoalMinutes.toString()) }
        Dialog(onDismissRequest = { showGoalDialog = false }) {
            GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(18.dp)) {
                Text("Edit Daily Study Goal", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = p.textPrimary)
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Goal Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = mins, onValueChange = { mins = it.filter(Char::isDigit).take(3) }, label = { Text("Target Minutes (15-720)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(14.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(modifier = Modifier.clip(RoundedCornerShape(50)).background(p.cardAlt).clickable { showGoalDialog = false }.padding(horizontal = 18.dp, vertical = 11.dp)) {
                        Text("Cancel", color = p.textMuted)
                    }
                    CornerSpreadPill(
                        onClick = { onUpdateDailyGoal(mins.toIntOrNull() ?: 180, title); showGoalDialog = false },
                        modifier = Modifier.weight(1f), contentPadding = PaddingValues(vertical = 11.dp)
                    ) { Text("Save Goal", color = Color.White, fontWeight = FontWeight.Bold) }
                }
            }
        }
    }

    if (showTaskDialog) {
        val t = editingTask
        var title by remember { mutableStateOf(t?.title.orEmpty()) }
        var mins by remember { mutableStateOf((t?.targetMinutes ?: 25).toString()) }
        var due by remember { mutableStateOf(t?.dueDateIso?.ifBlank { state.todayIso } ?: state.todayIso) }
        var subjId by remember { mutableStateOf(t?.subjectId ?: state.activeSubjectId) }
        Dialog(onDismissRequest = { showTaskDialog = false }) {
            GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(18.dp)) {
                Text(if (t == null) "New Study Task" else "Edit Task", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = p.textPrimary)
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = title, onValueChange = { title = it }, label = { Text("Task Title") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = p.accent, unfocusedBorderColor = p.border, focusedTextColor = p.textPrimary, unfocusedTextColor = p.textPrimary)
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = mins, onValueChange = { mins = it.filter(Char::isDigit).take(3) }, label = { Text("Min") }, singleLine = true, modifier = Modifier.width(86.dp))
                    OutlinedTextField(value = due, onValueChange = { due = it }, label = { Text("Date (yyyy-MM-dd)") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                if (state.subjects.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        state.subjects.forEach { s ->
                            val sel = subjId == s.id
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(if (sel) Color(s.colorHex).copy(alpha = 0.25f) else p.cardAlt)
                                    .border(1.dp, if (sel) Color(s.colorHex) else p.border, RoundedCornerShape(50))
                                    .clickable { subjId = if (sel) null else s.id }
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) { Text(s.name, fontSize = 11.sp, color = p.textPrimary) }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(modifier = Modifier.clip(RoundedCornerShape(50)).background(p.cardAlt).clickable { showTaskDialog = false }.padding(horizontal = 18.dp, vertical = 11.dp)) {
                        Text("Cancel", color = p.textMuted)
                    }
                    CornerSpreadPill(
                        onClick = {
                            if (title.isNotBlank()) {
                                if (t == null) onAddTask(title, mins.toIntOrNull() ?: 25, subjId, due)
                                else onEditTask(t.id, title, mins.toIntOrNull() ?: 25, subjId, due)
                                showTaskDialog = false
                            }
                        },
                        modifier = Modifier.weight(1f), contentPadding = PaddingValues(vertical = 11.dp)
                    ) { Text(if (t == null) "Add Task" else "Save", color = Color.White, fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}
