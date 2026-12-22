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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mayank.studyflow.data.AppState
import com.mayank.studyflow.data.StudyTask
import com.mayank.studyflow.data.TaskPriority
import com.mayank.studyflow.ui.theme.CornerSpreadPill
import com.mayank.studyflow.ui.theme.LocalStudyFlowColors

private enum class TaskFilter(val label: String) {
    ALL("All"),
    ACTIVE("Active"),
    DONE("Done")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TasksScreen(
    state: AppState,
    onAddTask: (title: String, subjectId: String?, targetMinutes: Int, priority: TaskPriority) -> Unit,
    onEditTask: (taskId: String, title: String, subjectId: String?, targetMinutes: Int, priority: TaskPriority) -> Unit,
    onToggleTask: (String) -> Unit,
    onDeleteTask: (String) -> Unit,
    onFocusTask: (taskId: String, subjectId: String?, minutes: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalStudyFlowColors.current
    var filter by remember { mutableStateOf(TaskFilter.ALL) }
    var subjectFilter by remember { mutableStateOf<String?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<StudyTask?>(null) }

    val subjectMap = remember(state.subjects) { state.subjects.associateBy { it.id } }

    val filteredTasks = remember(state.tasks, filter, subjectFilter) {
        state.tasks
            .filter { task ->
                when (filter) {
                    TaskFilter.ALL -> true
                    TaskFilter.ACTIVE -> !task.completed
                    TaskFilter.DONE -> task.completed
                }
            }
            .filter { task -> subjectFilter == null || task.subjectId == subjectFilter }
            .sortedWith(
                compareBy<StudyTask> { it.completed }
                    .thenByDescending { it.priority.ordinal }
                    .thenByDescending { it.createdAt }
            )
    }

    val activeCount = remember(state.tasks) { state.tasks.count { !it.completed } }
    val doneCount = remember(state.tasks) { state.tasks.count { it.completed } }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        // Header + Add button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Tasks", color = colors.textPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text(
                    "$activeCount active • $doneCount completed",
                    color = colors.textMuted,
                    fontSize = 12.sp
                )
            }
            CornerSpreadPill(
                isPrimary = true,
                onClick = { showAddDialog = true },
                modifier = Modifier.height(40.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Text("New Task", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // Filter row (All / Active / Done)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TaskFilter.entries.forEach { tab ->
                val selected = filter == tab
                val count = when (tab) {
                    TaskFilter.ALL -> state.tasks.size
                    TaskFilter.ACTIVE -> activeCount
                    TaskFilter.DONE -> doneCount
                }
                CornerSpreadPill(
                    isPrimary = selected,
                    onClick = { filter = tab },
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp)
                ) {
                    Text(
                        text = "${tab.label} ($count)",
                        color = if (selected) Color.White else colors.textMuted,
                        fontSize = 12.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }

        // Optional subject filter strip (only shown when user has created subjects)
        if (state.subjects.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CornerSpreadPill(
                    isSelected = subjectFilter == null,
                    onClick = { subjectFilter = null },
                    modifier = Modifier.height(30.dp)
                ) {
                    Text(
                        "All Subjects",
                        color = colors.textPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 10.dp)
                    )
                }
                state.subjects.forEach { sub ->
                    val active = subjectFilter == sub.id
                    CornerSpreadPill(
                        isSelected = active,
                        onClick = { subjectFilter = if (active) null else sub.id },
                        modifier = Modifier.height(30.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(Modifier.size(7.dp).clip(CircleShape).background(Color(sub.colorHex)))
                            Text(sub.name, color = colors.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        if (filteredTasks.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(colors.surface)
                    .border(1.dp, colors.border, RoundedCornerShape(18.dp))
                    .padding(28.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (state.tasks.isEmpty()) "No tasks yet" else "No matching tasks",
                        color = colors.textPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = if (state.tasks.isEmpty()) "Tap + New Task to plan what you want to finish today (+20 XP per task)."
                        else "Try switching filters to see more tasks.",
                        color = colors.textMuted,
                        fontSize = 12.sp
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 110.dp)
            ) {
                items(filteredTasks, key = { it.id }) { task ->
                    val subject = task.subjectId?.let { subjectMap[it] }
                    val priorityColor = Color(task.priority.colorHex)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(colors.surface)
                            .border(
                                1.dp,
                                if (!task.completed && task.priority == TaskPriority.HIGH) priorityColor.copy(alpha = 0.45f) else colors.border,
                                RoundedCornerShape(18.dp)
                            )
                            .clickable { onToggleTask(task.id) }
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = if (task.completed) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = "Complete task",
                            tint = if (task.completed) colors.accent else colors.textMuted,
                            modifier = Modifier.size(24.dp)
                        )

                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = task.title,
                                color = if (task.completed) colors.textMuted else colors.textPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                // Priority badge
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(priorityColor.copy(alpha = 0.16f))
                                        .padding(horizontal = 7.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Box(Modifier.size(6.dp).clip(CircleShape).background(priorityColor))
                                    Text(task.priority.label, color = priorityColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                                Text("${task.targetMinutes}m", color = colors.textMuted, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                                if (subject != null) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Box(Modifier.size(6.dp).clip(CircleShape).background(Color(subject.colorHex)))
                                        Text(
                                            subject.name,
                                            color = colors.textMuted,
                                            fontSize = 11.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        if (!task.completed) {
                            CornerSpreadPill(
                                onClick = { onFocusTask(task.id, task.subjectId, task.targetMinutes) },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = "Focus on task", tint = colors.accent, modifier = Modifier.size(18.dp))
                            }
                        }
                        IconButton(
                            onClick = { editingTask = task },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit task", tint = colors.textMuted, modifier = Modifier.size(17.dp))
                        }
                        IconButton(
                            onClick = { onDeleteTask(task.id) },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete task", tint = Color(0xFFF87171), modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        TaskEditorDialog(
            titleLabel = "New Study Task",
            initialTitle = "",
            initialSubjectId = state.selectedSubjectId,
            initialMinutes = 25,
            initialPriority = TaskPriority.NORMAL,
            state = state,
            onDismiss = { showAddDialog = false },
            onSave = { title, subId, mins, pri ->
                onAddTask(title, subId, mins, pri)
                showAddDialog = false
            }
        )
    }

    editingTask?.let { task ->
        TaskEditorDialog(
            titleLabel = "Edit Task",
            initialTitle = task.title,
            initialSubjectId = task.subjectId,
            initialMinutes = task.targetMinutes,
            initialPriority = task.priority,
            state = state,
            onDismiss = { editingTask = null },
            onSave = { title, subId, mins, pri ->
                onEditTask(task.id, title, subId, mins, pri)
                editingTask = null
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TaskEditorDialog(
    titleLabel: String,
    initialTitle: String,
    initialSubjectId: String?,
    initialMinutes: Int,
    initialPriority: TaskPriority,
    state: AppState,
    onDismiss: () -> Unit,
    onSave: (String, String?, Int, TaskPriority) -> Unit
) {
    val colors = LocalStudyFlowColors.current
    var title by remember { mutableStateOf(initialTitle) }
    var subjectId by remember { mutableStateOf(initialSubjectId) }
    var targetMinutes by remember { mutableIntStateOf(initialMinutes.coerceIn(5, 180)) }
    var priority by remember { mutableStateOf(initialPriority) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        title = { Text(titleLabel, color = colors.textPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    placeholder = { Text("Task title...", color = colors.textMuted) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.accent,
                        unfocusedBorderColor = colors.border,
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary
                    )
                )

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Priority", color = colors.textMuted, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TaskPriority.entries.forEach { p ->
                            val picked = priority == p
                            val pColor = Color(p.colorHex)
                            CornerSpreadPill(
                                isSelected = picked,
                                onClick = { priority = p },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(34.dp)
                            ) {
                                Text(
                                    p.label,
                                    color = if (picked) pColor else colors.textMuted,
                                    fontSize = 12.sp,
                                    fontWeight = if (picked) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }

                Column {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Target Duration", color = colors.textMuted, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                        Text("$targetMinutes min", color = colors.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Slider(
                        value = targetMinutes.toFloat(),
                        onValueChange = { targetMinutes = ((it.toInt() / 5) * 5).coerceIn(5, 180) },
                        valueRange = 5f..180f,
                        colors = SliderDefaults.colors(thumbColor = colors.accent, activeTrackColor = colors.accent)
                    )
                }

                if (state.subjects.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Subject (optional)", color = colors.textMuted, fontSize = 11.sp, fontWeight = FontWeight.Medium)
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
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (title.isNotBlank()) onSave(title, subjectId, targetMinutes, priority)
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
