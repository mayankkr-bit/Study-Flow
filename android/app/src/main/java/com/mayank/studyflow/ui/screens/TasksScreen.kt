package com.mayank.studyflow.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mayank.studyflow.data.AppState
import com.mayank.studyflow.data.DateKeys
import com.mayank.studyflow.data.SUBJECT_COLOR_PRESETS
import com.mayank.studyflow.ui.theme.LocalStudyFlowColors

private enum class TasksSection(val label: String) {
    TASKS("Tasks"),
    SUBJECTS("Subjects"),
    EXAMS("Exams")
}

@Composable
fun TasksScreen(
    state: AppState,
    onAddTask: (title: String, subjectId: String?, targetMin: Int) -> Unit,
    onToggleTask: (String) -> Unit,
    onDeleteTask: (String) -> Unit,
    onFocusTask: (String, Int) -> Unit,
    onAddSubject: (name: String, colorHex: Long) -> Unit,
    onDeleteSubject: (String) -> Unit,
    onAddExam: (title: String, subjectId: String?, dateKey: String) -> Unit,
    onDeleteExam: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalStudyFlowColors.current
    var section by remember { mutableStateOf(TasksSection.TASKS) }

    val subjectMap = remember(state.subjects) { state.subjects.associateBy { it.id } }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Text(
            text = "Tasks & Subjects",
            color = colors.textPrimary,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Clean workspace — add only what you study",
            color = colors.textMuted,
            fontSize = 12.sp
        )

        Spacer(Modifier.height(14.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(colors.surface)
                .border(1.dp, colors.border, RoundedCornerShape(14.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            TasksSection.entries.forEach { tab ->
                val active = section == tab
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (active) colors.accent else Color.Transparent)
                        .clickable { section = tab }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tab.label,
                        color = if (active) Color.White else colors.textMuted,
                        fontSize = 13.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        when (section) {
            TasksSection.TASKS -> {
                var taskTitle by remember { mutableStateOf("") }
                var selectedSubId by remember { mutableStateOf<String?>(null) }
                var targetMin by remember { mutableIntStateOf(25) }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(colors.surface)
                        .border(1.dp, colors.border, RoundedCornerShape(18.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = taskTitle,
                        onValueChange = { taskTitle = it },
                        placeholder = { Text("Add a study task...", color = colors.textMuted) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.accent,
                            unfocusedBorderColor = colors.border,
                            focusedTextColor = colors.textPrimary,
                            unfocusedTextColor = colors.textPrimary
                        )
                    )
                    if (state.subjects.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(state.subjects, key = { it.id }) { sub ->
                                val picked = selectedSubId == sub.id
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(
                                            if (picked) Color(sub.colorHex).copy(alpha = 0.28f) else colors.surfaceVariant
                                        )
                                        .border(
                                            1.dp,
                                            if (picked) Color(sub.colorHex) else colors.border,
                                            RoundedCornerShape(999.dp)
                                        )
                                        .clickable { selectedSubId = if (picked) null else sub.id }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(sub.name, color = colors.textPrimary, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(15, 25, 45, 60).forEach { m ->
                                val picked = targetMin == m
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(if (picked) colors.accent.copy(alpha = 0.22f) else colors.surfaceVariant)
                                        .clickable { targetMin = m }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text("${m}m", color = colors.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                }
                            }
                        }
                        Button(
                            onClick = {
                                if (taskTitle.isNotBlank()) {
                                    onAddTask(taskTitle, selectedSubId, targetMin)
                                    taskTitle = ""
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
                            shape = RoundedCornerShape(999.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 110.dp)
                ) {
                    if (state.tasks.isEmpty()) {
                        item(key = "empty_tasks") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("No tasks yet — add your first goal above.", color = colors.textMuted, fontSize = 13.sp)
                            }
                        }
                    }
                    items(state.tasks, key = { it.id }) { task ->
                        val sub = task.subjectId?.let { subjectMap[it] }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(colors.surface)
                                .border(1.dp, colors.border, RoundedCornerShape(16.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { onToggleTask(task.id) }, modifier = Modifier.size(32.dp)) {
                                Icon(
                                    imageVector = if (task.completed) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                    contentDescription = "Complete task",
                                    tint = if (task.completed) colors.accent else colors.textMuted
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = task.title,
                                    color = if (task.completed) colors.textMuted else colors.textPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("${task.targetMinutes}m", color = colors.textMuted, fontSize = 11.sp)
                                    if (sub != null) {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(Color(sub.colorHex))
                                        )
                                        Text(sub.name, color = Color(sub.colorHex), fontSize = 11.sp, fontWeight = FontWeight.Medium)
                                    }
                                }
                            }
                            if (!task.completed) {
                                IconButton(onClick = { onFocusTask(task.id, task.targetMinutes) }) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = "Focus", tint = colors.accent)
                                }
                            }
                            IconButton(onClick = { onDeleteTask(task.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = colors.textMuted)
                            }
                        }
                    }
                }
            }

            TasksSection.SUBJECTS -> {
                var name by remember { mutableStateOf("") }
                var chosenColor by remember { mutableLongStateOf(SUBJECT_COLOR_PRESETS.first()) }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(colors.surface)
                        .border(1.dp, colors.border, RoundedCornerShape(18.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        placeholder = { Text("Custom subject name...", color = colors.textMuted) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.accent,
                            unfocusedBorderColor = colors.border,
                            focusedTextColor = colors.textPrimary,
                            unfocusedTextColor = colors.textPrimary
                        )
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SUBJECT_COLOR_PRESETS.forEach { hex ->
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(Color(hex))
                                        .border(
                                            width = if (chosenColor == hex) 2.5.dp else 0.dp,
                                            color = if (chosenColor == hex) Color.White else Color.Transparent,
                                            shape = CircleShape
                                        )
                                        .clickable { chosenColor = hex }
                                )
                            }
                        }
                        Button(
                            onClick = {
                                if (name.isNotBlank()) {
                                    onAddSubject(name, chosenColor)
                                    name = ""
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text("Add", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 110.dp)
                ) {
                    if (state.subjects.isEmpty()) {
                        item(key = "empty_subjects") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("No subjects yet — create your own above.", color = colors.textMuted, fontSize = 13.sp)
                            }
                        }
                    }
                    items(state.subjects, key = { it.id }) { sub ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(colors.surface)
                                .border(1.dp, colors.border, RoundedCornerShape(16.dp))
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(Color(sub.colorHex))
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(sub.name, color = colors.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                            IconButton(onClick = { onDeleteSubject(sub.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete subject", tint = colors.textMuted)
                            }
                        }
                    }
                }
            }

            TasksSection.EXAMS -> {
                var examTitle by remember { mutableStateOf("") }
                var dateKey by remember { mutableStateOf(DateKeys.daysAgo(-7)) }
                var selectedSubId by remember { mutableStateOf<String?>(null) }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(colors.surface)
                        .border(1.dp, colors.border, RoundedCornerShape(18.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = examTitle,
                        onValueChange = { examTitle = it },
                        placeholder = { Text("Exam title (e.g., Midterm)", color = colors.textMuted) },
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
                        label = { Text("Date (yyyy-MM-dd)", color = colors.textMuted, fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.accent,
                            unfocusedBorderColor = colors.border,
                            focusedTextColor = colors.textPrimary,
                            unfocusedTextColor = colors.textPrimary
                        )
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(7 to "+7d", 14 to "+2w", 30 to "+1m").forEach { (days, lbl) ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(colors.surfaceVariant)
                                        .clickable { dateKey = DateKeys.daysAgo(-days) }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(lbl, color = colors.textPrimary, fontSize = 12.sp)
                                }
                            }
                        }
                        Button(
                            onClick = {
                                if (examTitle.isNotBlank() && dateKey.matches(Regex("\\d{4}-\\d{2}-\\d{2}"))) {
                                    onAddExam(examTitle, selectedSubId, dateKey)
                                    examTitle = ""
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text("Add", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 110.dp)
                ) {
                    if (state.exams.isEmpty()) {
                        item(key = "empty_exams") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("No exams added yet — track countdowns here.", color = colors.textMuted, fontSize = 13.sp)
                            }
                        }
                    }
                    items(state.exams, key = { it.id }) { exam ->
                        val daysLeft = DateKeys.daysUntil(exam.dateKey)
                        val badgeText = when {
                            daysLeft < 0 -> "Done"
                            daysLeft == 0 -> "Today"
                            else -> "${daysLeft}d left"
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(colors.surface)
                                .border(1.dp, colors.border, RoundedCornerShape(16.dp))
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(exam.title, color = colors.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                                Text(exam.dateKey, color = colors.textMuted, fontSize = 11.sp)
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(colors.accent.copy(alpha = 0.2f))
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text(badgeText, color = colors.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            IconButton(onClick = { onDeleteExam(exam.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete exam", tint = colors.textMuted)
                            }
                        }
                    }
                }
            }
        }
    }
}
