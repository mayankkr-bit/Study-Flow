package com.mayank.studyflow.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mayank.studyflow.data.SessionTimeSplitter
import com.mayank.studyflow.data.StudyFlowUiState
import com.mayank.studyflow.data.StudySessionLog
import com.mayank.studyflow.data.StudySubject
import com.mayank.studyflow.ui.theme.GlassCard
import com.mayank.studyflow.ui.theme.StudyFlowTheme
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Calendar
import java.util.Locale

private data class ProjectAggregate(
    val id: String,
    val label: String,
    val color: Color,
    val minutes: Int
)

private fun aggregateProjects(
    sessions: List<StudySessionLog>,
    subjects: List<StudySubject>,
    fallbackAccent: Color
): List<ProjectAggregate> {
    if (sessions.isEmpty()) return emptyList()
    val subjectById = subjects.associateBy { it.id }
    val palette = StudyFlowUiState.SUBJECT_PALETTE
    val grouped = linkedMapOf<String, ProjectAggregate>()

    sessions.forEach { sess ->
        val mins = sess.durationMinutes.coerceAtLeast(0)
        if (mins == 0) return@forEach
        val sub = sess.subjectId?.let { subjectById[it] }
        val key = sub?.id ?: sess.subjectName?.takeIf { it.isNotBlank() }?.lowercase(Locale.US) ?: "__general__"
        val label = sub?.name ?: sess.subjectName?.takeIf { it.isNotBlank() } ?: "General Focus"
        val resolvedColor = when {
            sub != null -> Color(sub.colorHex)
            sess.subjectColorHex != null -> Color(sess.subjectColorHex)
            key == "__general__" -> fallbackAccent
            else -> Color(palette[grouped.size % palette.size])
        }
        val prev = grouped[key]
        grouped[key] = if (prev != null) {
            prev.copy(minutes = prev.minutes + mins)
        } else {
            ProjectAggregate(id = key, label = label, color = resolvedColor, minutes = mins)
        }
    }
    return grouped.values.sortedByDescending { it.minutes }
}

private fun formatDurationCompact(minutes: Int): String {
    val safe = minutes.coerceAtLeast(0)
    val h = safe / 60
    val m = safe % 60
    return when {
        h > 0 && m > 0 -> "${h}h ${m}m"
        h > 0 -> "${h}h"
        else -> "${m}m"
    }
}

/**
 * 1. Focus Time Horizontal Bars card (Focus To-Do inspired pure Canvas).
 * Shows subject/project label, sleek thin rounded color bar, and right-aligned duration.
 */
@Composable
fun FocusTimeHorizontalBarsCard(
    sessions: List<StudySessionLog>,
    subjects: List<StudySubject>,
    modifier: Modifier = Modifier
) {
    val colors = StudyFlowTheme.colors
    val items = remember(sessions, subjects, colors.accentStart) {
        aggregateProjects(sessions, subjects, colors.accentStart).take(8)
    }
    val maxMinutes = remember(items) { (items.maxOfOrNull { it.minutes } ?: 1).coerceAtLeast(1) }
    val animProgress by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
        label = "horizBarsAnim"
    )

    GlassCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        contentPadding = PaddingValues(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = "Focus Time by Project",
                color = colors.textPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )

            if (items.isEmpty()) {
                Text(
                    text = "Complete a focus session to see time bars by subject.",
                    color = colors.textSecondary,
                    fontSize = 12.sp
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items.forEach { proj ->
                        val targetFraction = (proj.minutes.toFloat() / maxMinutes.toFloat()).coerceIn(0f, 1f)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(proj.color)
                                    )
                                    Text(
                                        text = proj.label,
                                        color = colors.textPrimary,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = formatDurationCompact(proj.minutes),
                                    color = colors.textSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                            ) {
                                val r = CornerRadius(size.height / 2f, size.height / 2f)
                                drawRoundRect(
                                    color = if (colors.isDark) Color.White.copy(alpha = 0.08f) else Color(0xFF0F172A).copy(alpha = 0.07f),
                                    cornerRadius = r,
                                    size = size
                                )
                                val fillW = (size.width * targetFraction * animProgress).coerceAtLeast(if (targetFraction > 0f) size.height else 0f)
                                if (fillW > 0f) {
                                    drawRoundRect(
                                        color = proj.color,
                                        cornerRadius = r,
                                        size = Size(fillW, size.height)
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

/**
 * 2. Project Time Distribution Donut Chart (pure Compose Canvas).
 * Displays total focus hours centered inside the ring with an outer legend showing hours & %.
 */
@Composable
fun ProjectTimeDistributionDonutCard(
    sessions: List<StudySessionLog>,
    subjects: List<StudySubject>,
    modifier: Modifier = Modifier
) {
    val colors = StudyFlowTheme.colors
    val items = remember(sessions, subjects, colors.accentStart) {
        aggregateProjects(sessions, subjects, colors.accentStart).take(6)
    }
    val totalMinutes = remember(items) { items.sumOf { it.minutes } }
    val safeTotal = totalMinutes.coerceAtLeast(1)
    val sweepAnim by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 560, easing = FastOutSlowInEasing),
        label = "donutSweepAnim"
    )

    GlassCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        contentPadding = PaddingValues(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = "Project Time Distribution",
                color = colors.textPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )

            if (items.isEmpty() || totalMinutes <= 0) {
                Text(
                    text = "No project distribution data yet. Start focusing to populate this chart.",
                    color = colors.textSecondary,
                    fontSize = 12.sp
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(
                        modifier = Modifier.size(126.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.size(126.dp)) {
                            val strokeW = 14.dp.toPx()
                            val inset = strokeW / 2f + 2.dp.toPx()
                            val diameter = (size.minDimension - inset * 2f).coerceAtLeast(1f)
                            val arcTopLeft = Offset(inset, inset)
                            val arcSize = Size(diameter, diameter)

                            // Base subtle ring
                            drawArc(
                                color = if (colors.isDark) Color.White.copy(alpha = 0.08f) else Color(0xFF0F172A).copy(alpha = 0.07f),
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = arcTopLeft,
                                size = arcSize,
                                style = Stroke(width = strokeW)
                            )

                            val gapDeg = if (items.size > 1) 2.5f else 0f
                            var startDeg = -90f
                            items.forEach { proj ->
                                val rawSweep = (proj.minutes.toFloat() / safeTotal.toFloat()) * 360f * sweepAnim
                                val drawSweep = (rawSweep - gapDeg).coerceAtLeast(0.8f)
                                drawArc(
                                    color = proj.color,
                                    startAngle = startDeg,
                                    sweepAngle = drawSweep,
                                    useCenter = false,
                                    topLeft = arcTopLeft,
                                    size = arcSize,
                                    style = Stroke(width = strokeW, cap = StrokeCap.Butt)
                                )
                                startDeg += rawSweep
                            }
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = String.format(Locale.US, "%.1fh", totalMinutes / 60f),
                                color = colors.textPrimary,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                            Text(
                                text = "Total Focus",
                                color = colors.textSecondary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        items.forEach { proj ->
                            val pct = ((proj.minutes * 100f) / safeTotal.toFloat()).toInt().coerceIn(0, 100)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(proj.color)
                                    )
                                    Text(
                                        text = proj.label,
                                        color = colors.textPrimary,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "${formatDurationCompact(proj.minutes)} · $pct%",
                                    color = colors.textSecondary,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * 3. Pomodoro Records Daily Timeline Grid (pure Compose Canvas).
 * Y-axis = Today, Yesterday, recent dates; X-axis = 0:00, 4:00, 8:00, 12:00, 16:00, 20:00.
 */
@Composable
fun PomodoroRecordsTimelineCard(
    sessions: List<StudySessionLog>,
    subjects: List<StudySubject>,
    modifier: Modifier = Modifier
) {
    val colors = StudyFlowTheme.colors
    val today = remember { SessionTimeSplitter.currentLocalDate() }
    val dateFmt = remember { DateTimeFormatter.ofPattern("MMM d", Locale.US) }
    val subjectById = remember(subjects) { subjects.associateBy { it.id } }

    val recentDays = remember(today) {
        (0..6).map { offset ->
            val d = today.minusDays(offset.toLong())
            val key = d.format(SessionTimeSplitter.DAY_KEY_FORMATTER)
            val label = when (offset) {
                0 -> "Today"
                1 -> "Yesterday"
                else -> d.format(dateFmt)
            }
            key to label
        }
    }
    val sessionsByDay = remember(sessions) { sessions.groupBy { it.dayKey } }
    val hasAnyRecords = remember(recentDays, sessionsByDay) {
        recentDays.any { (key, _) -> !sessionsByDay[key].isNullOrEmpty() }
    }

    GlassCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        contentPadding = PaddingValues(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "Pomodoro Records",
                color = colors.textPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )

            if (!hasAnyRecords) {
                Text(
                    text = "Recent daily timeline blocks will appear here after you finish a focus session.",
                    color = colors.textSecondary,
                    fontSize = 12.sp
                )
            } else {
                // X-axis time headers
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Spacer(modifier = Modifier.width(66.dp))
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        listOf("0:00", "4:00", "8:00", "12:00", "16:00", "20:00").forEach { tick ->
                            Text(
                                text = tick,
                                color = colors.textMuted,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                // 7 daily timeline rows
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    val gridLineColor = if (colors.isDark) Color.White.copy(alpha = 0.08f) else Color(0xFF0F172A).copy(alpha = 0.07f)
                    val trackColor = if (colors.isDark) Color.White.copy(alpha = 0.04f) else Color(0xFF0F172A).copy(alpha = 0.04f)
                    recentDays.forEach { (dayKey, label) ->
                        val daySessions = sessionsByDay[dayKey].orEmpty()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = label,
                                color = if (daySessions.isNotEmpty()) colors.textPrimary else colors.textMuted,
                                fontSize = 10.5.sp,
                                fontWeight = if (label == "Today") FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.width(66.dp)
                            )
                            Canvas(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(16.dp)
                            ) {
                                val r = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                                drawRoundRect(color = trackColor, cornerRadius = r, size = size)

                                // Subtle vertical 4-hour guide lines
                                for (h in listOf(4, 8, 12, 16, 20)) {
                                    val x = size.width * (h / 24f)
                                    drawLine(
                                        color = gridLineColor,
                                        start = Offset(x, 0f),
                                        end = Offset(x, size.height),
                                        strokeWidth = 1.dp.toPx()
                                    )
                                }

                                daySessions.forEach { sess ->
                                    val startFrac: Float
                                    val endFrac: Float
                                    if (sess.startTimeMs > 0L && sess.endTimeMs > sess.startTimeMs) {
                                        val startCal = Calendar.getInstance().apply { timeInMillis = sess.startTimeMs }
                                        val endCal = Calendar.getInstance().apply { timeInMillis = sess.endTimeMs }
                                        val sMin = startCal.get(Calendar.HOUR_OF_DAY) * 60 + startCal.get(Calendar.MINUTE)
                                        val eMin = endCal.get(Calendar.HOUR_OF_DAY) * 60 + endCal.get(Calendar.MINUTE)
                                        val safeStart = sMin.coerceIn(0, 1439)
                                        val safeEnd = if (eMin > safeStart) eMin.coerceAtMost(1440) else (safeStart + sess.durationMinutes.coerceAtLeast(15)).coerceAtMost(1440)
                                        startFrac = safeStart / 1440f
                                        endFrac = safeEnd / 1440f
                                    } else {
                                        val sMin = (sess.hourOfDay.coerceIn(0, 23) * 60).toFloat()
                                        val eMin = (sMin + sess.durationMinutes.coerceAtLeast(15)).coerceAtMost(1440f)
                                        startFrac = sMin / 1440f
                                        endFrac = eMin / 1440f
                                    }
                                    val x = size.width * startFrac
                                    val w = (size.width * (endFrac - startFrac)).coerceAtLeast(4.dp.toPx()).coerceAtMost(size.width - x)
                                    val sub = sess.subjectId?.let { subjectById[it] }
                                    val blockColor = when {
                                        sub != null -> Color(sub.colorHex)
                                        sess.subjectColorHex != null -> Color(sess.subjectColorHex)
                                        else -> colors.accentStart
                                    }
                                    drawRoundRect(
                                        color = blockColor.copy(alpha = 0.88f),
                                        topLeft = Offset(x, 2.dp.toPx()),
                                        size = Size(w, (size.height - 4.dp.toPx()).coerceAtLeast(2f)),
                                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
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

/**
 * 4. Focus Time Goal Calendar (monthly Mo-Su grid with tiny circular goal rings around each day).
 */
@Composable
fun FocusGoalCalendarCard(
    sessions: List<StudySessionLog>,
    dailyMinutesByDate: Map<String, Int>,
    dailyGoalMinutes: Int,
    modifier: Modifier = Modifier
) {
    val colors = StudyFlowTheme.colors
    val today = remember { SessionTimeSplitter.currentLocalDate() }
    var displayedMonth by remember { mutableStateOf(YearMonth.from(today)) }
    val monthFmt = remember { DateTimeFormatter.ofPattern("MMMM yyyy", Locale.US) }
    val safeGoal = dailyGoalMinutes.coerceAtLeast(15)

    val mergedDailyMinutes = remember(sessions, dailyMinutesByDate) {
        val fromHistory = sessions.groupBy { it.dayKey }.mapValues { (_, list) -> list.sumOf { it.durationMinutes } }
        val result = dailyMinutesByDate.toMutableMap()
        fromHistory.forEach { (k, v) ->
            result[k] = maxOf(result[k] ?: 0, v)
        }
        result
    }

    val firstOfMonth = remember(displayedMonth) { displayedMonth.atDay(1) }
    val leadingBlanks = remember(firstOfMonth) {
        (firstOfMonth.dayOfWeek.value - DayOfWeek.MONDAY.value + 7) % 7
    }
    val daysInMonth = remember(displayedMonth) { displayedMonth.lengthOfMonth() }
    val totalCells = remember(leadingBlanks, daysInMonth) {
        val raw = leadingBlanks + daysInMonth
        ((raw + 6) / 7) * 7
    }

    GlassCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        contentPadding = PaddingValues(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Focus Time Goal Calendar",
                        color = colors.textPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Daily goal: ${formatDurationCompact(safeGoal)}",
                        color = colors.textSecondary,
                        fontSize = 11.sp
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(colors.pillBg)
                            .clickable { displayedMonth = displayedMonth.minusMonths(1) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChevronLeft,
                            contentDescription = "Previous month",
                            tint = colors.textPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = displayedMonth.format(monthFmt),
                        color = colors.textPrimary,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(colors.pillBg)
                            .clickable {
                                if (displayedMonth.isBefore(YearMonth.from(today))) {
                                    displayedMonth = displayedMonth.plusMonths(1)
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = "Next month",
                            tint = if (displayedMonth.isBefore(YearMonth.from(today))) colors.textPrimary else colors.textMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Day of week headers: Mo..Su
            Row(modifier = Modifier.fillMaxWidth()) {
                listOf("Mo", "Tu", "We", "Th", "Fr", "Sa", "Su").forEach { dLabel ->
                    Text(
                        text = dLabel,
                        color = colors.textMuted,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            val ringTrackColor = if (colors.isDark) Color.White.copy(alpha = 0.12f) else Color(0xFF0F172A).copy(alpha = 0.10f)
            val rows = totalCells / 7
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (r in 0 until rows) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        for (c in 0 until 7) {
                            val cellIdx = r * 7 + c
                            val dayNum = cellIdx - leadingBlanks + 1
                            if (dayNum < 1 || dayNum > daysInMonth) {
                                Spacer(modifier = Modifier.weight(1f))
                            } else {
                                val cellDate: LocalDate = displayedMonth.atDay(dayNum)
                                val key = cellDate.format(SessionTimeSplitter.DAY_KEY_FORMATTER)
                                val mins = (mergedDailyMinutes[key] ?: 0).coerceAtLeast(0)
                                val frac = (mins.toFloat() / safeGoal.toFloat()).coerceIn(0f, 1f)
                                val isToday = cellDate == today
                                val isGoalMet = frac >= 1f
                                val ringColor = if (isGoalMet) colors.success else colors.accentStart

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(34.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Canvas(modifier = Modifier.size(30.dp)) {
                                        val strokeW = 2.4.dp.toPx()
                                        val inset = strokeW / 2f
                                        val d = (size.minDimension - strokeW).coerceAtLeast(1f)
                                        drawArc(
                                            color = ringTrackColor,
                                            startAngle = -90f,
                                            sweepAngle = 360f,
                                            useCenter = false,
                                            topLeft = Offset(inset, inset),
                                            size = Size(d, d),
                                            style = Stroke(width = strokeW)
                                        )
                                        if (frac > 0.005f) {
                                            drawArc(
                                                color = ringColor,
                                                startAngle = -90f,
                                                sweepAngle = frac * 360f,
                                                useCenter = false,
                                                topLeft = Offset(inset, inset),
                                                size = Size(d, d),
                                                style = Stroke(width = strokeW, cap = StrokeCap.Round)
                                            )
                                        }
                                    }
                                    Text(
                                        text = dayNum.toString(),
                                        color = when {
                                            isToday -> colors.accentStart
                                            mins > 0 -> colors.textPrimary
                                            else -> colors.textSecondary
                                        },
                                        fontSize = 10.5.sp,
                                        fontWeight = if (isToday || isGoalMet) FontWeight.ExtraBold else FontWeight.Medium,
                                        maxLines = 1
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
