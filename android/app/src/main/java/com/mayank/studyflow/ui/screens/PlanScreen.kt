package com.mayank.studyflow.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mayank.studyflow.data.AppState
import com.mayank.studyflow.data.DateKeys
import com.mayank.studyflow.data.TaskPriority
import com.mayank.studyflow.data.TimerMode
import com.mayank.studyflow.ui.theme.CornerSpreadPill
import com.mayank.studyflow.ui.theme.LocalStudyFlowColors

private data class PlannedBlock(
    val id: String,
    val title: String,
    val reason: String,
    val subjectId: String?,
    val subjectName: String?,
    val subjectColorHex: Long?,
    val taskId: String?,
    val minutes: Int,
    val isBreak: Boolean = false
)

@Composable
fun PlanScreen(
    state: AppState,
    onStartBlock: (subjectId: String?, taskId: String?, minutes: Int) -> Unit,
    onChangeDailyGoal: (Int) -> Unit,
    onGoToCalendar: () -> Unit,
    onGoToTasks: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalStudyFlowColors.current
    var shuffleSeed by remember { mutableIntStateOf(0) }
    var targetMinutes by remember(state.dailyGoalMinutes) { mutableIntStateOf(state.dailyGoalMinutes.coerceIn(30, 480)) }

    val remainingMinutes = remember(targetMinutes, state.todayMinutes) {
        (targetMinutes - state.todayMinutes).coerceAtLeast(30)
    }

    val planBlocks = remember(state.subjects, state.exams, state.tasks, state.sessions, remainingMinutes, state.defaultBreakMinutes, shuffleSeed) {
        buildSmartDailyPlan(
            state = state,
            budgetMinutes = remainingMinutes,
            breakMinutes = state.defaultBreakMinutes,
            shuffleSeed = shuffleSeed
        )
    }

    val focusBlocksCount = remember(planBlocks) { planBlocks.count { !it.isBreak } }
    val plannedFocusMinutes = remember(planBlocks) { planBlocks.filterNot { it.isBreak }.sumOf { it.minutes } }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 110.dp)
    ) {
        item(key = "header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Smart Study Plan", color = colors.textPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "$focusBlocksCount blocks • ${plannedFocusMinutes}m planned for today",
                        color = colors.textMuted,
                        fontSize = 12.sp
                    )
                }
                CornerSpreadPill(
                    onClick = { shuffleSeed++ },
                    modifier = Modifier.height(38.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Regenerate", tint = colors.accent, modifier = Modifier.size(16.dp))
                        Text("Refresh", color = colors.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Daily Budget Card
        item(key = "budget") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(colors.surface)
                    .border(1.dp, colors.border, RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.AutoAwesome, null, tint = colors.accent, modifier = Modifier.size(16.dp))
                        Text("Daily Target", color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Text(
                        "${targetMinutes / 60}h ${targetMinutes % 60}m",
                        color = colors.accent,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Slider(
                    value = targetMinutes.toFloat(),
                    onValueChange = { targetMinutes = ((it.toInt() / 15) * 15).coerceIn(30, 480) },
                    onValueChangeFinished = { onChangeDailyGoal(targetMinutes) },
                    valueRange = 30f..480f,
                    colors = SliderDefaults.colors(thumbColor = colors.accent, activeTrackColor = colors.accent)
                )
                Text(
                    text = if (state.todayMinutes >= targetMinutes) {
                        "Goal reached (${state.todayMinutes}m today) — here's a bonus revision plan."
                    } else {
                        "${state.todayMinutes}m logged today • ${targetMinutes - state.todayMinutes}m left to hit your goal."
                    },
                    color = colors.textMuted,
                    fontSize = 11.sp
                )
            }
        }

        // Empty-state tips when user hasn't added subjects or exams yet
        if (state.subjects.isEmpty() && state.exams.isEmpty() && state.tasks.none { !it.completed }) {
            item(key = "tips") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(colors.surface)
                        .border(1.dp, colors.accent.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "Personalize your planner",
                        color = colors.textPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        "Add subjects on the Timer screen, tasks in Tasks, or exam dates in Calendar so StudyFlow prioritizes urgent topics automatically.",
                        color = colors.textMuted,
                        fontSize = 12.sp
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CornerSpreadPill(onClick = onGoToTasks, modifier = Modifier.weight(1f).height(34.dp)) {
                            Text("Add Tasks", color = colors.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        CornerSpreadPill(onClick = onGoToCalendar, modifier = Modifier.weight(1f).height(34.dp)) {
                            Text("Add Exams", color = colors.accentSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Daily Focus Blocks
        itemsIndexed(planBlocks, key = { _, b -> b.id }) { _, block ->
            if (block.isBreak) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surfaceVariant)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("☕ ${block.title}", color = colors.textMuted, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    Text("${block.minutes} min", color = colors.textMuted, fontSize = 11.sp)
                }
            } else {
                val dotColor = block.subjectColorHex?.let { Color(it) } ?: colors.accent
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(colors.surface)
                        .border(1.dp, dotColor.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = block.title,
                            color = colors.textPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("${block.minutes} min", color = dotColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            if (block.subjectName != null) {
                                Text("• ${block.subjectName}", color = colors.textMuted, fontSize = 11.sp)
                            }
                        }
                        Text(block.reason, color = colors.textMuted, fontSize = 11.sp)
                    }
                    CornerSpreadPill(
                        isPrimary = true,
                        onClick = { onStartBlock(block.subjectId, block.taskId, block.minutes) },
                        modifier = Modifier.height(36.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(3.dp))
                            Text("Start", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

private fun buildSmartDailyPlan(
    state: AppState,
    budgetMinutes: Int,
    breakMinutes: Int,
    shuffleSeed: Int
): List<PlannedBlock> {
    val today = DateKeys.today()
    val subjectMap = state.subjects.associateBy { it.id }
    val todayMinutesBySubject = state.sessions
        .filter { it.dateKey == today && it.mode != TimerMode.BREAK && it.subjectId != null }
        .groupBy { it.subjectId!! }
        .mapValues { (_, list) -> list.sumOf { it.minutes } }

    // Weight subjects by exam urgency + least studied today
    val upcomingExams = state.exams
        .map { it to DateKeys.daysUntil(it.dateKey) }
        .filter { it.second >= 0 }
        .sortedBy { it.second }

    val orderedSubjects = state.subjects.sortedByDescending { sub ->
        val studiedToday = todayMinutesBySubject[sub.id] ?: 0
        val nearestExamDays = upcomingExams.firstOrNull { it.first.subjectId == sub.id }?.second
        val urgencyScore = when {
            nearestExamDays == null -> 15
            nearestExamDays <= 2 -> 120
            nearestExamDays <= 7 -> 80
            nearestExamDays <= 14 -> 45
            else -> 25
        }
        val balanceBonus = (90 - studiedToday).coerceAtLeast(0)
        urgencyScore + balanceBonus
    }

    val pendingTasks = state.tasks
        .filter { !it.completed }
        .sortedWith(compareByDescending<com.mayank.studyflow.data.StudyTask> { it.priority.ordinal }.thenBy { it.createdAt })

    val result = mutableListOf<PlannedBlock>()
    var spent = 0
    var idx = 0

    // Seed tasks first (high priority first)
    val candidates = mutableListOf<PlannedBlock>()
    pendingTasks.take(6).forEach { task ->
        val sub = task.subjectId?.let { subjectMap[it] }
        val priNote = when (task.priority) {
            TaskPriority.HIGH -> "High priority task"
            TaskPriority.NORMAL -> "Pending task"
            TaskPriority.LOW -> "Quick win task"
        }
        candidates.add(
            PlannedBlock(
                id = "task_${task.id}",
                title = task.title,
                reason = priNote,
                subjectId = task.subjectId,
                subjectName = sub?.name,
                subjectColorHex = sub?.colorHex,
                taskId = task.id,
                minutes = task.targetMinutes.coerceIn(15, 60)
            )
        )
    }

    // Add balanced subject focus blocks
    if (orderedSubjects.isNotEmpty()) {
        val shifted = if (shuffleSeed == 0) orderedSubjects
        else {
            val offset = shuffleSeed % orderedSubjects.size
            orderedSubjects.drop(offset) + orderedSubjects.take(offset)
        }
        shifted.forEach { sub ->
            val nearestExam = upcomingExams.firstOrNull { it.first.subjectId == sub.id }
            val studied = todayMinutesBySubject[sub.id] ?: 0
            val reason = when {
                nearestExam != null && nearestExam.second == 0 -> "${nearestExam.first.title} is today!"
                nearestExam != null && nearestExam.second <= 7 -> "Exam in ${nearestExam.second}d: ${nearestExam.first.title}"
                studied == 0 -> "Not studied yet today — keep balanced"
                else -> "${studied}m today — reinforce key concepts"
            }
            val mins = when {
                nearestExam != null && nearestExam.second <= 3 -> 50
                else -> 35
            }
            candidates.add(
                PlannedBlock(
                    id = "sub_${sub.id}",
                    title = "Deep Focus: ${sub.name}",
                    reason = reason,
                    subjectId = sub.id,
                    subjectName = sub.name,
                    subjectColorHex = sub.colorHex,
                    taskId = null,
                    minutes = mins
                )
            )
        }
    }

    if (candidates.isEmpty()) {
        val blockLen = if (budgetMinutes >= 100) 50 else 25
        while (spent < budgetMinutes && idx < 4) {
            val remaining = budgetMinutes - spent
            val m = minOf(blockLen, remaining).coerceAtLeast(15)
            val label = when (idx) {
                0 -> "Warm-up Focus Block"
                1 -> "Deep Study Session"
                2 -> "Practice & Active Recall"
                else -> "Review & Summary"
            }
            result.add(
                PlannedBlock(
                    id = "gen_$idx",
                    title = label,
                    reason = "Balanced Pomodoro block",
                    subjectId = null,
                    subjectName = null,
                    subjectColorHex = null,
                    taskId = null,
                    minutes = m
                )
            )
            spent += m
            if (spent < budgetMinutes && idx < 3) {
                result.add(
                    PlannedBlock(
                        id = "brk_$idx",
                        title = "Rest & Recharge Break",
                        reason = "Stretch & hydrate",
                        subjectId = null,
                        subjectName = null,
                        subjectColorHex = null,
                        taskId = null,
                        minutes = breakMinutes,
                        isBreak = true
                    )
                )
            }
            idx++
        }
        return result
    }

    var cursor = 0
    while (spent < budgetMinutes && result.count { !it.isBreak } < 6) {
        val template = candidates[cursor % candidates.size]
        val remaining = budgetMinutes - spent
        val blockMins = if (remaining < template.minutes && remaining >= 15) remaining else template.minutes
        result.add(template.copy(id = "${template.id}_$cursor", minutes = blockMins))
        spent += blockMins
        cursor++
        if (spent < budgetMinutes && result.count { !it.isBreak } < 6) {
            result.add(
                PlannedBlock(
                    id = "brk_$cursor",
                    title = "Short Break",
                    reason = "Reset focus",
                    subjectId = null,
                    subjectName = null,
                    subjectColorHex = null,
                    taskId = null,
                    minutes = breakMinutes,
                    isBreak = true
                )
            )
        }
    }
    return result
}
