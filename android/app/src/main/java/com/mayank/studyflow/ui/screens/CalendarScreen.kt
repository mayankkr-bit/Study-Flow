package com.mayank.studyflow.ui.screens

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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mayank.studyflow.data.AppState
import com.mayank.studyflow.data.DateKeys
import com.mayank.studyflow.data.ExamItem
import com.mayank.studyflow.data.TimerMode
import com.mayank.studyflow.ui.theme.CornerSpreadPill
import com.mayank.studyflow.ui.theme.LocalStudyFlowColors
import java.util.Calendar

@Composable
fun CalendarScreen(
    state: AppState,
    onAddExam: (title: String, subjectId: String?, dateKey: String) -> Unit,
    onEditExam: (examId: String, title: String, subjectId: String?, dateKey: String) -> Unit,
    onDeleteExam: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalStudyFlowColors.current
    val now = remember { Calendar.getInstance() }
    var viewYear by remember { mutableIntStateOf(now.get(Calendar.YEAR)) }
    var viewMonth by remember { mutableIntStateOf(now.get(Calendar.MONTH)) }
    var selectedDateKey by remember { mutableStateOf(DateKeys.today()) }
    var showAddExam by remember { mutableStateOf(false) }
    var editingExam by remember { mutableStateOf<ExamItem?>(null) }

    val subjectMap = remember(state.subjects) { state.subjects.associateBy { it.id } }

    val minutesByDate = remember(state.sessions) {
        state.sessions
            .filter { it.mode != TimerMode.BREAK }
            .groupBy { it.dateKey }
            .mapValues { (_, list) -> list.sumOf { it.minutes } }
    }
    val examsByDate = remember(state.exams) {
        state.exams.groupBy { it.dateKey }
    }

    val daysInMonth = remember(viewYear, viewMonth) {
        val c = Calendar.getInstance().apply {
            set(Calendar.YEAR, viewYear)
            set(Calendar.MONTH, viewMonth)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        c.getActualMaximum(Calendar.DAY_OF_MONTH)
    }
    val firstDayOffset = remember(viewYear, viewMonth) {
        val c = Calendar.getInstance().apply {
            set(Calendar.YEAR, viewYear)
            set(Calendar.MONTH, viewMonth)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        (c.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY).coerceIn(0, 6)
    }

    val selectedDayMinutes = minutesByDate[selectedDateKey] ?: 0
    val selectedDaySessions = remember(state.sessions, selectedDateKey) {
        state.sessions.filter { it.dateKey == selectedDateKey && it.mode != TimerMode.BREAK }
    }
    val selectedDayExams = examsByDate[selectedDateKey].orEmpty()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 110.dp)
    ) {
        // Header + Add Exam
        item(key = "cal_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Calendar & Exams", color = colors.textPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text("${state.exams.size} countdowns tracked", color = colors.textMuted, fontSize = 12.sp)
                }
                CornerSpreadPill(
                    isPrimary = true,
                    onClick = { showAddExam = true },
                    modifier = Modifier.height(40.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Rounded.Add, null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Text("Add Exam", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Interactive Monthly Activity Calendar
        item(key = "cal_grid") {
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
                    IconButton(onClick = {
                        if (viewMonth == 0) {
                            viewMonth = 11
                            viewYear--
                        } else viewMonth--
                    }) {
                        Icon(Icons.Rounded.ChevronLeft, contentDescription = "Prev Month", tint = colors.textPrimary)
                    }
                    Text(
                        DateKeys.monthLabel(viewYear, viewMonth),
                        color = colors.textPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = {
                        if (viewMonth == 11) {
                            viewMonth = 0
                            viewYear++
                        } else viewMonth++
                    }) {
                        Icon(Icons.Rounded.ChevronRight, contentDescription = "Next Month", tint = colors.textPrimary)
                    }
                }

                // Weekday headers
                Row(modifier = Modifier.fillMaxWidth()) {
                    listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat").forEach { d ->
                        Text(
                            text = d,
                            color = colors.textMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                val totalCells = firstDayOffset + daysInMonth
                val rows = (totalCells + 6) / 7
                val todayKey = DateKeys.today()

                for (row in 0 until rows) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        for (col in 0 until 7) {
                            val cellIndex = row * 7 + col
                            val dayNum = cellIndex - firstDayOffset + 1
                            if (dayNum < 1 || dayNum > daysInMonth) {
                                Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                            } else {
                                val key = DateKeys.keyFor(viewYear, viewMonth, dayNum)
                                val mins = minutesByDate[key] ?: 0
                                val hasExam = examsByDate.containsKey(key)
                                val isSelected = key == selectedDateKey
                                val isToday = key == todayKey

                                val heatAlpha = when {
                                    mins >= 120 -> 0.58f
                                    mins >= 60 -> 0.38f
                                    mins >= 25 -> 0.24f
                                    mins > 0 -> 0.14f
                                    else -> 0f
                                }

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            when {
                                                mins > 0 -> colors.accent.copy(alpha = heatAlpha)
                                                else -> colors.surfaceVariant.copy(alpha = 0.45f)
                                            }
                                        )
                                        .border(
                                            width = if (isSelected || isToday) 1.5.dp else 0.dp,
                                            color = when {
                                                isSelected -> colors.accentSecondary
                                                isToday -> colors.accent
                                                else -> Color.Transparent
                                            },
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                        .clickable { selectedDateKey = key },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = "$dayNum",
                                            color = if (mins > 0 || isSelected || isToday) colors.textPrimary else colors.textMuted,
                                            fontSize = 12.sp,
                                            fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium
                                        )
                                        if (hasExam) {
                                            Box(
                                                modifier = Modifier
                                                    .size(5.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(0xFFF43F5E))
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

        // Selected Day Detail Card
        item(key = "selected_day") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(colors.surface)
                    .border(1.dp, colors.accent.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(selectedDateKey, color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "${selectedDayMinutes}m • ${selectedDaySessions.size} sessions",
                        color = colors.accent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                if (selectedDayExams.isNotEmpty()) {
                    selectedDayExams.forEach { ex ->
                        Text("📌 Exam: ${ex.title}", color = Color(0xFFFB7185), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                if (selectedDaySessions.isEmpty() && selectedDayExams.isEmpty()) {
                    Text("No focus sessions or exams logged for this date.", color = colors.textMuted, fontSize = 12.sp)
                }
            }
        }

        // Exam Countdowns Header
        item(key = "exam_header") {
            Text(
                "Upcoming Exam Countdowns",
                color = colors.textPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        if (state.exams.isEmpty()) {
            item(key = "exam_empty") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(colors.surface)
                        .border(1.dp, colors.border, RoundedCornerShape(18.dp))
                        .padding(20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "No exams added yet. Tap + Add Exam to track countdowns and power your Smart Study Plan.",
                        color = colors.textMuted,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            items(state.exams, key = { it.id }) { exam ->
                val daysLeft = DateKeys.daysUntil(exam.dateKey)
                val sub = exam.subjectId?.let { subjectMap[it] }
                val badgeColor = when {
                    daysLeft < 0 -> colors.textMuted
                    daysLeft <= 3 -> Color(0xFFEF4444)
                    daysLeft <= 10 -> Color(0xFFF59E0B)
                    else -> colors.accent
                }
                val badgeText = when {
                    daysLeft < 0 -> "Done"
                    daysLeft == 0 -> "Today"
                    else -> "${daysLeft}d left"
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(colors.surface)
                        .border(1.dp, badgeColor.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                        .clickable { selectedDateKey = exam.dateKey }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(badgeColor.copy(alpha = 0.16f))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(badgeText, color = badgeColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            exam.title,
                            color = colors.textPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(exam.dateKey, color = colors.textMuted, fontSize = 11.sp)
                            if (sub != null) {
                                Box(Modifier.size(6.dp).clip(CircleShape).background(Color(sub.colorHex)))
                                Text(sub.name, color = colors.textMuted, fontSize = 11.sp)
                            }
                        }
                    }
                    IconButton(onClick = { editingExam = exam }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit Exam", tint = colors.textMuted, modifier = Modifier.size(17.dp))
                    }
                    IconButton(onClick = { onDeleteExam(exam.id) }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete Exam", tint = Color(0xFFF87171), modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }

    if (showAddExam) {
        ExamEditorDialog(
            dialogTitle = "Add Exam Countdown",
            initialTitle = "",
            initialSubjectId = state.selectedSubjectId,
            initialDateKey = selectedDateKey,
            state = state,
            onDismiss = { showAddExam = false },
            onSave = { title, subId, date ->
                onAddExam(title, subId, date)
                selectedDateKey = date
                showAddExam = false
            }
        )
    }

    editingExam?.let { exam ->
        ExamEditorDialog(
            dialogTitle = "Edit Exam Countdown",
            initialTitle = exam.title,
            initialSubjectId = exam.subjectId,
            initialDateKey = exam.dateKey,
            state = state,
            onDismiss = { editingExam = null },
            onSave = { title, subId, date ->
                onEditExam(exam.id, title, subId, date)
                selectedDateKey = date
                editingExam = null
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExamEditorDialog(
    dialogTitle: String,
    initialTitle: String,
    initialSubjectId: String?,
    initialDateKey: String,
    state: AppState,
    onDismiss: () -> Unit,
    onSave: (String, String?, String) -> Unit
) {
    val colors = LocalStudyFlowColors.current
    var title by remember { mutableStateOf(initialTitle) }
    var dateKey by remember { mutableStateOf(initialDateKey) }
    var subjectId by remember { mutableStateOf(initialSubjectId) }

    val dateValid = remember(dateKey) { Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(dateKey.trim()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        title = { Text(dialogTitle, color = colors.textPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    placeholder = { Text("Exam or test name...", color = colors.textMuted) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.accent,
                        unfocusedBorderColor = colors.border,
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary
                    )
                )
                OutlinedTextField(
                    value = dateKey,
                    onValueChange = { dateKey = it },
                    label = { Text("Date (YYYY-MM-DD)", color = colors.textMuted) },
                    singleLine = true,
                    isError = dateKey.isNotBlank() && !dateValid,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.accent,
                        unfocusedBorderColor = colors.border,
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary
                    )
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(3, 7, 14, 30).forEach { offset ->
                        CornerSpreadPill(
                            onClick = {
                                val c = Calendar.getInstance()
                                c.add(Calendar.DAY_OF_YEAR, offset)
                                dateKey = DateKeys.format(c.time)
                            },
                            modifier = Modifier.weight(1f).height(28.dp)
                        ) {
                            Text("+${offset}d", color = colors.accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                if (state.subjects.isNotEmpty()) {
                    Text("Subject (optional)", color = colors.textMuted, fontSize = 11.sp)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        CornerSpreadPill(
                            isSelected = subjectId == null,
                            onClick = { subjectId = null },
                            modifier = Modifier.height(30.dp)
                        ) {
                            Text("None", color = colors.textPrimary, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 10.dp))
                        }
                        state.subjects.forEach { sub ->
                            CornerSpreadPill(
                                isSelected = subjectId == sub.id,
                                onClick = { subjectId = sub.id },
                                modifier = Modifier.height(30.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Box(Modifier.size(7.dp).clip(CircleShape).background(Color(sub.colorHex)))
                                    Text(sub.name, color = colors.textPrimary, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (title.isNotBlank() && dateValid) onSave(title, subjectId, dateKey.trim())
            }) {
                Text("Save", color = colors.accent, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = colors.textMuted)
            }
        }
    )
}
