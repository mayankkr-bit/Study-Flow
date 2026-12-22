package com.mayank.studyflow.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.mayank.studyflow.data.ExamImportance
import com.mayank.studyflow.data.StudyFlowState
import com.mayank.studyflow.data.formatIsoDate
import com.mayank.studyflow.data.parseIsoDate
import com.mayank.studyflow.ui.theme.CornerSpreadPill
import com.mayank.studyflow.ui.theme.GlassCard
import com.mayank.studyflow.ui.theme.LocalStudyPalette
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun CalendarScreen(
    state: StudyFlowState,
    onScrollingChanged: (Boolean) -> Unit,
    onAddExam: (title: String, dateIso: String, timeHhMm: String, subjectId: String?, importance: ExamImportance) -> Unit,
    onDeleteExam: (String) -> Unit,
    onAddTaskOnDate: (title: String, targetMin: Int, dateIso: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalStudyPalette.current
    val scroll = rememberScrollState()
    LaunchedEffect(scroll.isScrollInProgress) { onScrollingChanged(scroll.isScrollInProgress) }

    // Live 1-second tick for Exam Countdowns (Days / Hrs / Min / Sec)
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L)
            nowMs = System.currentTimeMillis()
        }
    }

    var monthOffset by remember { mutableIntStateOf(0) }
    var selectedDateIso by remember { mutableStateOf(state.todayIso) }
    var showAddExam by remember { mutableStateOf(false) }
    var showAddTask by remember { mutableStateOf(false) }

    val displayCal = remember(monthOffset) {
        Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, monthOffset)
        }
    }
    val monthTitle = remember(displayCal) { SimpleDateFormat("MMMM yyyy", Locale.US).format(displayCal.time) }
    val firstDayOfWeek = displayCal.get(Calendar.DAY_OF_WEEK) - 1 // 0..6 (Sun..Sat)
    val daysInMonth = displayCal.getActualMaximum(Calendar.DAY_OF_MONTH)

    val examDates = remember(state.exams) { state.exams.map { it.dateIso }.toSet() }
    val taskDates = remember(state.tasks) { state.tasks.filter { !it.completed && it.dueDateIso.isNotBlank() }.map { it.dueDateIso }.toSet() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Monthly Calendar Grid with rose exam dots & emerald task dots
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { monthOffset-- }) { Icon(Icons.Rounded.ChevronLeft, null, tint = p.textPrimary) }
                Text(monthTitle, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = p.textPrimary)
                IconButton(onClick = { monthOffset++ }) { Icon(Icons.Rounded.ChevronRight, null, tint = p.textPrimary) }
            }
            Row(modifier = Modifier.fillMaxWidth()) {
                listOf("Su", "Mo", "Tu", "We", "Th", "Fr", "Sa").forEach { d ->
                    Text(d, fontSize = 10.5.sp, color = p.textMuted, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                }
            }
            Spacer(Modifier.height(6.dp))
            val totalCells = ((firstDayOfWeek + daysInMonth + 6) / 7) * 7
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                for (row in 0 until totalCells / 7) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        for (col in 0 until 7) {
                            val idx = row * 7 + col
                            val dayNum = idx - firstDayOfWeek + 1
                            if (dayNum in 1..daysInMonth) {
                                val cellIso = String.format(Locale.US, "%04d-%02d-%02d", displayCal.get(Calendar.YEAR), displayCal.get(Calendar.MONTH) + 1, dayNum)
                                val isSel = cellIso == selectedDateIso
                                val isToday = cellIso == state.todayIso
                                val hasExam = cellIso in examDates
                                val hasTask = cellIso in taskDates
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(40.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isSel) p.accent.copy(alpha = 0.28f) else if (isToday) p.cardAlt else Color.Transparent)
                                        .border(1.dp, if (isSel) p.accent else if (isToday) p.accent.copy(alpha = 0.45f) else Color.Transparent, RoundedCornerShape(10.dp))
                                        .clickable { selectedDateIso = cellIso },
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text("$dayNum", fontSize = 12.sp, fontWeight = if (isSel || isToday) FontWeight.Bold else FontWeight.Medium, color = p.textPrimary)
                                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                        if (hasExam) Box(modifier = Modifier.size(5.dp).clip(CircleShape).background(Color(0xFFF43F5E)))
                                        if (hasTask) Box(modifier = Modifier.size(5.dp).clip(CircleShape).background(Color(0xFF10B981)))
                                    }
                                }
                            } else {
                                Spacer(modifier = Modifier.weight(1f).height(40.dp))
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(Color(0xFFF43F5E)))
                    Text("Exam", fontSize = 10.sp, color = p.textMuted)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(Color(0xFF10B981)))
                    Text("Task", fontSize = 10.sp, color = p.textMuted)
                }
            }
        }

        // Selected Date Panel
        GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(13.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Schedule · $selectedDateIso", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = p.textPrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "+ Task", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF10B981),
                        modifier = Modifier.clip(RoundedCornerShape(50)).background(Color(0xFF10B981).copy(alpha = 0.16f)).clickable { showAddTask = true }.padding(horizontal = 9.dp, vertical = 5.dp)
                    )
                    Text(
                        "+ Exam", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFFF43F5E),
                        modifier = Modifier.clip(RoundedCornerShape(50)).background(Color(0xFFF43F5E).copy(alpha = 0.16f)).clickable { showAddExam = true }.padding(horizontal = 9.dp, vertical = 5.dp)
                    )
                }
            }
            val dayExams = state.exams.filter { it.dateIso == selectedDateIso }
            val dayTasks = state.tasks.filter { it.dueDateIso == selectedDateIso }
            if (dayExams.isEmpty() && dayTasks.isEmpty()) {
                Spacer(Modifier.height(6.dp))
                Text("Nothing scheduled on this day.", fontSize = 12.sp, color = p.textMuted)
            } else {
                Spacer(Modifier.height(6.dp))
                dayExams.forEach { e ->
                    Text("• [EXAM] ${e.title} (${e.timeHhMm})", fontSize = 12.sp, color = Color(0xFFFDA4AF), fontWeight = FontWeight.SemiBold)
                }
                dayTasks.forEach { t ->
                    Text("• [TASK] ${t.title} (${t.targetMinutes}m)", fontSize = 12.sp, color = Color(0xFF6EE7B7))
                }
            }
        }

        // Exam Countdowns (Live Days / Hrs / Min / Sec + phase banners)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Exam Countdowns", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = p.textPrimary)
            CornerSpreadPill(onClick = { showAddExam = true }, contentPadding = PaddingValues(horizontal = 13.dp, vertical = 7.dp)) {
                Icon(Icons.Rounded.Add, null, tint = Color.White, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text("Add Exam", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }

        if (state.exams.isEmpty()) {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("No exams yet. Add an exam to activate live countdown ticks and phase banners.", fontSize = 12.5.sp, color = p.textMuted)
            }
        } else {
            state.exams.forEach { exam ->
                val targetCal = parseIsoDate(exam.dateIso)?.apply {
                    val tp = exam.timeHhMm.split(":")
                    set(Calendar.HOUR_OF_DAY, tp.getOrNull(0)?.toIntOrNull() ?: 9)
                    set(Calendar.MINUTE, tp.getOrNull(1)?.toIntOrNull() ?: 0)
                    set(Calendar.SECOND, 0)
                }
                val diffMs = (targetCal?.timeInMillis ?: nowMs) - nowMs
                val totalSec = (diffMs / 1000L).coerceAtLeast(0L)
                val days = totalSec / 86400L
                val hrs = (totalSec % 86400L) / 3600L
                val mins = (totalSec % 3600L) / 60L
                val secs = totalSec % 60L

                val (phaseName, phaseColor) = when {
                    diffMs <= 0L -> "Exam Day / Past" to Color(0xFF64748B)
                    days <= 1L -> "EVE PHASE" to Color(0xFFF43F5E)
                    days <= 7L -> "FINAL PHASE" to Color(0xFFF97316)
                    days <= 21L -> "RAMP PHASE" to Color(0xFFF59E0B)
                    else -> "BUILD PHASE" to Color(0xFF10B981)
                }

                GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = Color(exam.importance.colorHex).copy(alpha = 0.50f)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(phaseColor.copy(alpha = 0.22f)).padding(horizontal = 6.dp, vertical = 2.dp)
                                ) { Text(phaseName, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, color = phaseColor) }
                                Text(exam.importance.label.uppercase(), fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(exam.importance.colorHex))
                            }
                            Spacer(Modifier.height(3.dp))
                            Text(exam.title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = p.textPrimary)
                            Text("${exam.dateIso} · ${exam.timeHhMm}", fontSize = 11.sp, color = p.textMuted)
                        }
                        IconButton(onClick = { onDeleteExam(exam.id) }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Rounded.Delete, null, tint = Color(0xFFF43F5E), modifier = Modifier.size(16.dp))
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        CountdownBox("$days", "DAYS", p.accent, Modifier.weight(1f))
                        CountdownBox(String.format(Locale.US, "%02d", hrs), "HRS", p.accent2, Modifier.weight(1f))
                        CountdownBox(String.format(Locale.US, "%02d", mins), "MIN", p.textPrimary, Modifier.weight(1f))
                        CountdownBox(String.format(Locale.US, "%02d", secs), "SEC", Color(exam.importance.colorHex), Modifier.weight(1f))
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))
    }

    if (showAddExam) {
        var title by remember { mutableStateOf("") }
        var date by remember { mutableStateOf(selectedDateIso) }
        var time by remember { mutableStateOf("09:00") }
        var imp by remember { mutableStateOf(ExamImportance.HIGH) }
        Dialog(onDismissRequest = { showAddExam = false }) {
            GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(18.dp)) {
                Text("Add Exam Countdown", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = p.textPrimary)
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Exam Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Date (yyyy-MM-dd)") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = time, onValueChange = { time = it }, label = { Text("Time") }, singleLine = true, modifier = Modifier.width(88.dp))
                }
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ExamImportance.entries.forEach { i ->
                        val sel = imp == i
                        Box(
                            modifier = Modifier.weight(1f).clip(RoundedCornerShape(10.dp))
                                .background(if (sel) Color(i.colorHex).copy(alpha = 0.24f) else p.cardAlt)
                                .border(BorderStroke(1.dp, if (sel) Color(i.colorHex) else p.border), RoundedCornerShape(10.dp))
                                .clickable { imp = i }.padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) { Text(i.label, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = if (sel) Color(i.colorHex) else p.textMuted) }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(modifier = Modifier.clip(RoundedCornerShape(50)).background(p.cardAlt).clickable { showAddExam = false }.padding(horizontal = 18.dp, vertical = 11.dp)) {
                        Text("Cancel", color = p.textMuted)
                    }
                    CornerSpreadPill(
                        onClick = {
                            if (title.isNotBlank()) { onAddExam(title, date, time, state.activeSubjectId, imp); showAddExam = false }
                        },
                        modifier = Modifier.weight(1f), contentPadding = PaddingValues(vertical = 11.dp)
                    ) { Text("Save Exam", color = Color.White, fontWeight = FontWeight.Bold) }
                }
            }
        }
    }

    if (showAddTask) {
        var title by remember { mutableStateOf("") }
        var mins by remember { mutableStateOf("25") }
        Dialog(onDismissRequest = { showAddTask = false }) {
            GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(18.dp)) {
                Text("Add Task for $selectedDateIso", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = p.textPrimary)
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Task Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = mins, onValueChange = { mins = it.filter(Char::isDigit).take(3) }, label = { Text("Target Minutes") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(14.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(modifier = Modifier.clip(RoundedCornerShape(50)).background(p.cardAlt).clickable { showAddTask = false }.padding(horizontal = 18.dp, vertical = 11.dp)) {
                        Text("Cancel", color = p.textMuted)
                    }
                    CornerSpreadPill(
                        onClick = {
                            if (title.isNotBlank()) { onAddTaskOnDate(title, mins.toIntOrNull() ?: 25, selectedDateIso); showAddTask = false }
                        },
                        modifier = Modifier.weight(1f), contentPadding = PaddingValues(vertical = 11.dp)
                    ) { Text("Add", color = Color.White, fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}

@Composable
private fun CountdownBox(value: String, label: String, color: Color, modifier: Modifier = Modifier) {
    val p = LocalStudyPalette.current
    Column(
        modifier = modifier.clip(RoundedCornerShape(12.dp)).background(p.cardAlt).padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = color)
        Text(label, fontSize = 9.sp, color = p.textMuted, fontWeight = FontWeight.Bold)
    }
}
