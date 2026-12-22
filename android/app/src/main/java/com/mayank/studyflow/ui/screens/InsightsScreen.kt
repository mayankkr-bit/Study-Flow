package com.mayank.studyflow.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mayank.studyflow.data.AppState
import com.mayank.studyflow.data.DateKeys
import com.mayank.studyflow.data.TimerMode
import com.mayank.studyflow.ui.theme.LocalStudyFlowColors

@Composable
fun InsightsScreen(
    state: AppState,
    modifier: Modifier = Modifier
) {
    val colors = LocalStudyFlowColors.current
    val dayKeys = remember { (6 downTo 0).map { DateKeys.daysAgo(it) } }
    val lastWeekKeys = remember { (13 downTo 7).map { DateKeys.daysAgo(it) } }

    val thisWeekMinutes = remember(state.sessions, dayKeys) {
        dayKeys.map { k ->
            state.sessions.filter { it.dateKey == k && it.mode != TimerMode.BREAK }.sumOf { it.minutes }
        }
    }
    val lastWeekMinutes = remember(state.sessions, lastWeekKeys) {
        lastWeekKeys.map { k ->
            state.sessions.filter { it.dateKey == k && it.mode != TimerMode.BREAK }.sumOf { it.minutes }
        }
    }
    val tasksPerDay = remember(state.tasks, dayKeys) {
        dayKeys.map { k ->
            state.tasks.count { it.completed && it.completedDate == k }
        }
    }

    val subjectMap = remember(state.subjects) { state.subjects.associateBy { it.id } }
    val taskMap = remember(state.tasks) { state.tasks.associateBy { it.id } }
    val recentSessions = remember(state.sessions) {
        state.sessions.sortedByDescending { it.completedAt }.take(20)
    }

    var selectedWeekIdx by remember { mutableIntStateOf(6) }
    var selectedTaskIdx by remember { mutableIntStateOf(6) }

    val totalHours = remember(state.sessions) {
        state.sessions.filter { it.mode != TimerMode.BREAK }.sumOf { it.minutes } / 60f
    }
    val dailyFraction = (state.todayMinutes.toFloat() / state.dailyGoalMinutes.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    val animatedGoal by animateFloatAsState(dailyFraction, tween(450), label = "goalBar")

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Insights", color = colors.textPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)

        // Top KPI Row
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatCard("Today", "${state.todayMinutes}m", "Goal ${state.dailyGoalMinutes}m", Modifier.weight(1f))
            StatCard("Streak", "${state.currentStreak}d", "Freezes: ${state.streakFreezes}", Modifier.weight(1f))
            StatCard("Total", "%.1fh".format(totalHours), "Lv ${state.level}", Modifier.weight(1f))
        }

        // Daily Goal Progress Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(colors.surface)
                .border(1.dp, colors.border, RoundedCornerShape(18.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Daily Goal Progress", color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Text("${state.dailyGoalPercent}%", color = colors.accent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
            LinearProgressIndicator(
                progress = { animatedGoal },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = colors.accent,
                trackColor = colors.surfaceVariant
            )
        }

        // Interactive Tappable Bar Chart: This Week vs. Last Week (Hours)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(colors.surface)
                .border(1.dp, colors.border, RoundedCornerShape(18.dp))
                .padding(14.dp)
        ) {
            val maxMin = maxOf(
                thisWeekMinutes.maxOrNull() ?: 60,
                lastWeekMinutes.maxOrNull() ?: 60,
                60
            ).toFloat()

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("This Week vs. Last Week (Hours)", color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    val curHrs = thisWeekMinutes[selectedWeekIdx] / 60f
                    val prevHrs = lastWeekMinutes[selectedWeekIdx] / 60f
                    Text(
                        "${DateKeys.shortWeekday(dayKeys[selectedWeekIdx])}: %.1fh vs %.1fh last wk".format(curHrs, prevHrs),
                        color = colors.accent,
                        fontSize = 11.sp
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    LegendDot(colors.accent, "This")
                    LegendDot(colors.textMuted.copy(alpha = 0.5f), "Last")
                }
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                dayKeys.forEachIndexed { i, key ->
                    val twH = (thisWeekMinutes[i] / maxMin).coerceIn(0f, 1f)
                    val lwH = (lastWeekMinutes[i] / maxMin).coerceIn(0f, 1f)
                    val selected = selectedWeekIdx == i
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { selectedWeekIdx = i }
                            .padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Canvas(modifier = Modifier.height(100.dp).width(24.dp)) {
                            val barW = size.width * 0.40f
                            val hLast = (size.height * lwH).coerceAtLeast(4f)
                            val hThis = (size.height * twH).coerceAtLeast(4f)
                            drawRoundRect(
                                color = colors.textMuted.copy(alpha = if (selected) 0.55f else 0.30f),
                                topLeft = Offset(0f, size.height - hLast),
                                size = Size(barW, hLast),
                                cornerRadius = CornerRadius(6f, 6f)
                            )
                            drawRoundRect(
                                color = if (selected) colors.accentSecondary else colors.accent,
                                topLeft = Offset(barW + 4f, size.height - hThis),
                                size = Size(barW, hThis),
                                cornerRadius = CornerRadius(6f, 6f)
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = DateKeys.shortWeekday(key).take(3),
                            color = if (selected) colors.textPrimary else colors.textMuted,
                            fontSize = 10.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }
        }

        // Interactive Tappable Bar Chart: 7-Day Tasks Completed
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(colors.surface)
                .border(1.dp, colors.border, RoundedCornerShape(18.dp))
                .padding(14.dp)
        ) {
            val maxTasks = maxOf(tasksPerDay.maxOrNull() ?: 3, 3).toFloat()
            Text("7-Day Tasks Completed", color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text(
                "${DateKeys.shortWeekday(dayKeys[selectedTaskIdx])}: ${tasksPerDay[selectedTaskIdx]} completed",
                color = colors.accentSecondary,
                fontSize = 11.sp
            )
            Spacer(Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                dayKeys.forEachIndexed { i, key ->
                    val frac = (tasksPerDay[i] / maxTasks).coerceIn(0f, 1f)
                    val selected = selectedTaskIdx == i
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { selectedTaskIdx = i }
                            .padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Canvas(modifier = Modifier.height(78.dp).width(16.dp)) {
                            val hBar = (size.height * frac).coerceAtLeast(4f)
                            drawRoundRect(
                                color = if (selected) colors.accent else colors.accentSecondary.copy(alpha = 0.7f),
                                topLeft = Offset(0f, size.height - hBar),
                                size = Size(size.width, hBar),
                                cornerRadius = CornerRadius(6f, 6f)
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = DateKeys.shortWeekday(key).take(3),
                            color = if (selected) colors.textPrimary else colors.textMuted,
                            fontSize = 10.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }
        }

        // Subject Breakdown
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(colors.surface)
                .border(1.dp, colors.border, RoundedCornerShape(18.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Subject Breakdown", color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            val totalMin = state.sessions.filter { it.mode != TimerMode.BREAK }.sumOf { it.minutes }.coerceAtLeast(1)
            if (state.subjects.isEmpty()) {
                Text("Add subjects on the Timer screen to track per-subject focus time.", color = colors.textMuted, fontSize = 12.sp)
            } else {
                state.subjects.forEach { sub ->
                    val subMin = state.sessions
                        .filter { it.subjectId == sub.id && it.mode != TimerMode.BREAK }
                        .sumOf { it.minutes }
                    val pct = (subMin.toFloat() / totalMin.toFloat()).coerceIn(0f, 1f)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(8.dp).clip(CircleShape).background(Color(sub.colorHex)))
                                Spacer(Modifier.width(8.dp))
                                Text(sub.name, color = colors.textPrimary, fontSize = 13.sp)
                            }
                            Text("${subMin}m", color = colors.textMuted, fontSize = 12.sp)
                        }
                        LinearProgressIndicator(
                            progress = { pct },
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(999.dp)),
                            color = Color(sub.colorHex),
                            trackColor = colors.surfaceVariant
                        )
                    }
                }
            }
        }

        // Recent Session History
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(colors.surface)
                .border(1.dp, colors.border, RoundedCornerShape(18.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Session History", color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Text("${state.sessions.size} total", color = colors.textMuted, fontSize = 11.sp)
            }
            if (recentSessions.isEmpty()) {
                Text("Your completed focus, timer, and break sessions will appear here.", color = colors.textMuted, fontSize = 12.sp)
            } else {
                recentSessions.forEach { session ->
                    val sub = session.subjectId?.let { subjectMap[it] }
                    val task = session.taskId?.let { taskMap[it] }
                    val dotColor = when {
                        sub != null -> Color(sub.colorHex)
                        session.mode == TimerMode.BREAK -> Color(0xFF94A3B8)
                        else -> colors.accent
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.surfaceVariant)
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(Modifier.size(8.dp).clip(CircleShape).background(dotColor))
                            Column {
                                Text(
                                    text = task?.title ?: sub?.name ?: session.mode.label,
                                    color = colors.textPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = buildString {
                                        append(session.mode.label)
                                        if (sub != null && task != null) append(" • ${sub.name}")
                                        append(" • ${session.dateKey}")
                                    },
                                    color = colors.textMuted,
                                    fontSize = 10.sp
                                )
                            }
                        }
                        Text(
                            text = "${session.minutes}m",
                            color = if (session.mode == TimerMode.BREAK) colors.textMuted else colors.accent,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(104.dp))
    }
}

@Composable
private fun StatCard(label: String, value: String, sub: String, modifier: Modifier = Modifier) {
    val colors = LocalStudyFlowColors.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(colors.surface)
            .border(1.dp, colors.border, RoundedCornerShape(16.dp))
            .padding(12.dp)
    ) {
        Text(label, color = colors.textMuted, fontSize = 11.sp)
        Text(value, color = colors.textPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Text(sub, color = colors.accent, fontSize = 10.sp)
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    val colors = LocalStudyFlowColors.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(7.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(4.dp))
        Text(label, color = colors.textMuted, fontSize = 10.sp)
    }
}
