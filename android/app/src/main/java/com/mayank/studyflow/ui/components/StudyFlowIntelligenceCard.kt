package com.mayank.studyflow.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mayank.studyflow.data.StudyBlock
import com.mayank.studyflow.data.StudyFlowUiState
import com.mayank.studyflow.data.SubjectDifficulty
import com.mayank.studyflow.data.TaskPriority
import com.mayank.studyflow.ui.theme.GlassCard
import com.mayank.studyflow.ui.theme.GradientPillButton
import com.mayank.studyflow.ui.theme.LocalHapticsHelper
import com.mayank.studyflow.ui.theme.StudyFlowTheme
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToInt

/**
 * Pure on-device daily study briefing snapshot derived 100% offline from StudyFlowUiState.
 * Zero external network or AI API calls.
 */
@Immutable
data class DailyStudyBrief(
    val todayMinutes: Int,
    val dailyGoalMinutes: Int,
    val goalPercent: Int,
    val remainingToGoalMinutes: Int,
    val pendingHighPriorityCount: Int,
    val top3PendingCount: Int,
    val topTaskHeadline: String?,
    val nearestExamName: String?,
    val nearestExamDaysLeft: Int?,
    val nearestExamRequiredHoursPerDay: Float?,
    val weeklyTrendPercent: Int,
    val weeklyTrendText: String,
    val bestFocusWindowLabel: String,
    val suggestedFocusBlockMin: Int,
    val suggestedBreakMin: Int
)

@Immutable
data class SmartScheduleBlockItem(
    val studyBlock: StudyBlock,
    val breakAfterMinutes: Int,
    val slotLabel: String,
    val taskTitle: String?
)

/**
 * Pure offline computation engine for StudyFlow Intelligence.
 */
object StudyFlowIntelligenceEngine {

    private val DAY_KEY_FMT = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val LABEL_FMT = SimpleDateFormat("EEE, MMM d", Locale.US)

    fun computeBrief(state: StudyFlowUiState): DailyStudyBrief {
        val goal = state.dailyGoalMinutes.coerceAtLeast(1)
        val today = state.todayMinutes.coerceAtLeast(0)
        val pct = ((today * 100f) / goal.toFloat()).roundToInt().coerceIn(0, 999)
        val remGoal = (goal - today).coerceAtLeast(0)

        val pendingTasks = state.tasks.filter { !it.completed }
        val highPri = pendingTasks.filter { it.priority == TaskPriority.HIGH }
        val pinnedIds = state.personalization.pinnedTop3TaskIds
        val top3Pending = pendingTasks.filter { pinnedIds.contains(it.id) }
        val topHeadline = top3Pending.firstOrNull()?.title
            ?: highPri.firstOrNull()?.title
            ?: pendingTasks.firstOrNull()?.title

        // Nearest upcoming exam countdown & required daily pace
        val todayKey = DAY_KEY_FMT.format(Date())
        val upcoming = state.planner.targets
            .map { tgt -> tgt to daysBetweenKeys(todayKey, tgt.examDateKey) }
            .filter { it.second >= 0 }
            .minByOrNull { it.second }

        val nearestName = upcoming?.first?.name
        val nearestDays = upcoming?.second
        val nearestPace = upcoming?.let { (tgt, days) ->
            val remH = tgt.remainingHours.coerceAtLeast(0f)
            if (remH <= 0.05f) 0f else remH / days.coerceAtLeast(1).toFloat()
        }

        // Weekly trend vs previous 7 days
        val curWeek = state.insights.thisWeekReport.totalMinutes
        val prevWeek = state.insights.lastWeekReport.totalMinutes
        val trendPct = when {
            prevWeek <= 0 && curWeek > 0 -> 100
            prevWeek <= 0 -> 0
            else -> (((curWeek - prevWeek) * 100f) / prevWeek.toFloat()).roundToInt()
        }
        val trendText = when {
            prevWeek <= 0 && curWeek <= 0 -> "Log a session to unlock trend"
            prevWeek <= 0 && curWeek > 0 -> "+100% momentum started"
            trendPct > 0 -> "+$trendPct% sharper than last week"
            trendPct < 0 -> "${trendPct}% vs last week"
            else -> "Matching last week's pace"
        }

        // Best focus window weighted by duration AND FRESH energy reflection
        val bestWindow = detectBestFocusWindow(state)

        // Adaptive recommended Pomodoro/Deep-Focus rhythm
        val useDeepFocus = today >= 45 || state.insights.focusScore >= 65
        val recBlock = if (useDeepFocus) 50 else 25
        val recBreak = if (useDeepFocus) 10 else 5

        return DailyStudyBrief(
            todayMinutes = today,
            dailyGoalMinutes = goal,
            goalPercent = pct,
            remainingToGoalMinutes = remGoal,
            pendingHighPriorityCount = highPri.size,
            top3PendingCount = top3Pending.size,
            topTaskHeadline = topHeadline,
            nearestExamName = nearestName,
            nearestExamDaysLeft = nearestDays,
            nearestExamRequiredHoursPerDay = nearestPace,
            weeklyTrendPercent = trendPct,
            weeklyTrendText = trendText,
            bestFocusWindowLabel = bestWindow,
            suggestedFocusBlockMin = recBlock,
            suggestedBreakMin = recBreak
        )
    }

    private fun detectBestFocusWindow(state: StudyFlowUiState): String {
        val logs = state.sessionHistory
        if (logs.isEmpty()) return "07:00–09:00 (Morning starter)"

        val windowScores = DoubleArray(12) // 12 two-hour buckets: 0-2, 2-4, ... 22-24
        logs.forEach { log ->
            val bucket = (log.hourOfDay.coerceIn(0, 23) / 2).coerceIn(0, 11)
            val energyWeight = when (log.energyLevel?.uppercase(Locale.ROOT)) {
                "FRESH" -> 1.45
                "LOW" -> 0.72
                else -> 1.0
            }
            windowScores[bucket] += log.durationMinutes * energyWeight
        }

        val bestIdx = windowScores.indices.maxByOrNull { windowScores[it] } ?: 3
        val startH = bestIdx * 2
        val endH = (startH + 2) % 24
        val tag = when (startH) {
            in 4..7 -> "Dawn peak"
            in 8..11 -> "Morning peak"
            in 12..16 -> "Afternoon flow"
            in 17..20 -> "Evening peak"
            else -> "Late-night zone"
        }
        return "%02d:00–%02d:00 (%s)".format(startH, endH, tag)
    }

    /**
     * Generates a balanced set of Pomodoro / Deep-Focus blocks for today within [availableHours].
     */
    fun generateTodaySchedule(
        state: StudyFlowUiState,
        availableHours: Int
    ): List<SmartScheduleBlockItem> = generateTodaySchedule(state, availableHours.toFloat())

    fun generateTodaySchedule(
        state: StudyFlowUiState,
        availableHours: Float
    ): List<SmartScheduleBlockItem> {
        val safeHours = (Math.round(availableHours * 2f) / 2f).coerceIn(1f, 20f)
        val totalMinutes = Math.round(safeHours * 60f)
        val nowCal = Calendar.getInstance()
        val todayKey = DAY_KEY_FMT.format(nowCal.time)
        val todayLabel = "Today · ${LABEL_FMT.format(nowCal.time)}"

        // Build priority-ordered topic pool from pinned Top-3 tasks, high-pri tasks, pending tasks, then exam targets
        data class TopicSeed(
            val label: String,
            val targetId: String,
            val colorHex: Long,
            val difficulty: SubjectDifficulty,
            val daysUntilExam: Int,
            val taskTitle: String?
        )

        val subjectMap = state.subjects.associateBy { it.id }
        val pinnedIds = state.personalization.pinnedTop3TaskIds
        val orderedTasks = state.tasks
            .filter { !it.completed }
            .sortedWith(
                compareByDescending<com.mayank.studyflow.data.FocusTaskOption> { pinnedIds.contains(it.id) }
                    .thenByDescending { it.priority.ordinal }
            )

        val seeds = mutableListOf<TopicSeed>()
        orderedTasks.take(6).forEach { task ->
            val sub = task.subjectId?.let { subjectMap[it] }
            seeds.add(
                TopicSeed(
                    label = (sub?.name ?: task.title).take(24),
                    targetId = "smart_${task.id}",
                    colorHex = sub?.colorHex ?: 0xFFE11D48L,
                    difficulty = when (task.priority) {
                        TaskPriority.HIGH -> SubjectDifficulty.HARD
                        TaskPriority.MEDIUM -> SubjectDifficulty.MEDIUM
                        TaskPriority.LOW, TaskPriority.NONE -> SubjectDifficulty.EASY
                    },
                    daysUntilExam = 1,
                    taskTitle = task.title
                )
            )
        }
        state.planner.targets
            .sortedBy { daysBetweenKeys(todayKey, it.examDateKey).let { d -> if (d < 0) 999 else d } }
            .take(4)
            .forEach { tgt ->
                val d = daysBetweenKeys(todayKey, tgt.examDateKey).coerceAtLeast(0)
                if (seeds.none { it.label.equals(tgt.name, ignoreCase = true) }) {
                    seeds.add(
                        TopicSeed(
                            label = tgt.name.take(24),
                            targetId = tgt.id,
                            colorHex = tgt.colorHex,
                            difficulty = tgt.difficulty,
                            daysUntilExam = d,
                            taskTitle = null
                        )
                    )
                }
            }
        if (seeds.isEmpty()) {
            state.subjects.take(3).forEach { sub ->
                seeds.add(
                    TopicSeed(
                        label = sub.name.take(24),
                        targetId = "smart_${sub.id}",
                        colorHex = sub.colorHex,
                        difficulty = SubjectDifficulty.MEDIUM,
                        daysUntilExam = 7,
                        taskTitle = null
                    )
                )
            }
        }
        if (seeds.isEmpty()) {
            seeds.add(
                TopicSeed(
                    label = "Deep Focus",
                    targetId = "smart_core",
                    colorHex = 0xFFE11D48L,
                    difficulty = SubjectDifficulty.MEDIUM,
                    daysUntilExam = 7,
                    taskTitle = "Core Study Session"
                )
            )
        }

        val blockLength = if (safeHours >= 4f) 50 else 35
        val breakLength = if (safeHours >= 4f) 10 else 5
        val unitMinutes = blockLength + breakLength
        val blockCount = (totalMinutes / unitMinutes).coerceIn(2, 8)

        // Start schedule at next clean 15-minute slot from now
        val startCal = Calendar.getInstance().apply {
            val min = get(Calendar.MINUTE)
            val rounded = ((min + 14) / 15) * 15
            set(Calendar.MINUTE, rounded % 60)
            if (rounded >= 60) add(Calendar.HOUR_OF_DAY, 1)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val timeFmt = SimpleDateFormat("HH:mm", Locale.US)

        return (0 until blockCount).map { idx ->
            val seed = seeds[idx % seeds.size]
            val slotStart = timeFmt.format(startCal.time)
            startCal.add(Calendar.MINUTE, blockLength)
            val slotEnd = timeFmt.format(startCal.time)
            val isLast = idx == blockCount - 1
            val breakAfter = if (isLast) 0 else if ((idx + 1) % 3 == 0) breakLength + 5 else breakLength
            startCal.add(Calendar.MINUTE, breakAfter)

            val block = StudyBlock(
                id = "smart_${UUID.randomUUID().toString().take(8)}",
                targetId = seed.targetId,
                subjectName = seed.label,
                colorHex = seed.colorHex,
                dayKey = todayKey,
                dayLabel = todayLabel,
                recommendedMinutes = blockLength,
                difficulty = seed.difficulty,
                daysUntilExam = seed.daysUntilExam
            )
            SmartScheduleBlockItem(
                studyBlock = block,
                breakAfterMinutes = breakAfter,
                slotLabel = "$slotStart–$slotEnd",
                taskTitle = seed.taskTitle
            )
        }
    }

    private fun daysBetweenKeys(fromKey: String, toKey: String): Int {
        return try {
            val d1 = DAY_KEY_FMT.parse(fromKey) ?: return 0
            val d2 = DAY_KEY_FMT.parse(toKey) ?: return 0
            val diffMs = d2.time - d1.time
            ceil(diffMs.toDouble() / 86_400_000.0).toInt()
        } catch (_: Throwable) {
            0
        }
    }
}

/**
 * Sleek collapsible/expandable Daily Study Brief card with built-in 1-Tap Smart Schedule Builder.
 */
@Composable
fun StudyFlowIntelligenceCard(
    state: StudyFlowUiState,
    onBuildTodayPlan: (Float, List<StudyBlock>) -> Unit,
    onOpenPlanTab: () -> Unit = {},
    initiallyExpanded: Boolean = true,
    modifier: Modifier = Modifier
) {
    val colors = StudyFlowTheme.colors
    val haptics = LocalHapticsHelper.current
    val brief = remember(
        state.todayMinutes,
        state.dailyGoalMinutes,
        state.tasks,
        state.planner.targets,
        state.insights.thisWeekReport.totalMinutes,
        state.insights.lastWeekReport.totalMinutes,
        state.sessionHistory,
        state.personalization.pinnedTop3TaskIds
    ) { StudyFlowIntelligenceEngine.computeBrief(state) }

    val goalHours = (state.dailyGoalMinutes / 60f).coerceIn(1f, 20f)
    var expanded by remember { mutableStateOf(initiallyExpanded) }
    var selectedHours by remember(state.dailyGoalMinutes) { mutableFloatStateOf(goalHours) }
    var previewBlocks by remember { mutableStateOf<List<SmartScheduleBlockItem>>(emptyList()) }
    var planBuiltSuccess by remember { mutableStateOf(false) }

    GlassCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        elevated = true,
        contentPadding = PaddingValues(15.dp)
    ) {
        // Header row (tap to collapse/expand)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable {
                    haptics.tick()
                    expanded = !expanded
                }
                .padding(vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(colors.accentStart, colors.accentEnd)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(19.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "StudyFlow Intelligence",
                    color = colors.textPrimary,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Daily Brief · On-device & offline",
                    color = colors.textSecondary,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Surface(
                shape = CircleShape,
                color = colors.pillBg,
                border = BorderStroke(1.dp, colors.cardBorder)
            ) {
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = colors.textSecondary,
                    modifier = Modifier
                        .padding(5.dp)
                        .size(18.dp)
                )
            }
        }

        // Quick glance summary always visible
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BriefMiniStat(
                label = "Goal",
                value = "${brief.goalPercent.coerceAtMost(999)}%",
                tint = colors.accentStart,
                modifier = Modifier.weight(1f)
            )
            BriefMiniStat(
                label = "Trend",
                value = if (brief.weeklyTrendPercent > 0) "+${brief.weeklyTrendPercent}%" else "${brief.weeklyTrendPercent}%",
                tint = if (brief.weeklyTrendPercent >= 0) colors.success else colors.warning,
                modifier = Modifier.weight(1f)
            )
            BriefMiniStat(
                label = "High / Top-3",
                value = "${brief.pendingHighPriorityCount + brief.top3PendingCount}",
                tint = Color(0xFFF59E0B),
                modifier = Modifier.weight(1f)
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
            exit = shrinkVertically(spring(stiffness = Spring.StiffnessMedium)) + fadeOut()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Insight rows
                BriefInsightRow(
                    icon = Icons.Rounded.Schedule,
                    tint = colors.accentStart,
                    text = "Today: ${StudyFlowUiState.formatMinutesCompact(brief.todayMinutes)} of ${StudyFlowUiState.formatMinutesCompact(brief.dailyGoalMinutes)}" +
                        if (brief.remainingToGoalMinutes > 0) " (${StudyFlowUiState.formatMinutesCompact(brief.remainingToGoalMinutes)} left)" else " (goal hit!)"
                )

                BriefInsightRow(
                    icon = if (brief.weeklyTrendPercent >= 0) Icons.Rounded.TrendingUp else Icons.Rounded.TrendingDown,
                    tint = if (brief.weeklyTrendPercent >= 0) colors.success else colors.warning,
                    text = brief.weeklyTrendText
                )

                BriefInsightRow(
                    icon = Icons.Rounded.Bolt,
                    tint = Color(0xFF0EA5E9),
                    text = "Best focus window: ${brief.bestFocusWindowLabel}"
                )

                if (brief.nearestExamName != null && brief.nearestExamDaysLeft != null) {
                    val paceStr = brief.nearestExamRequiredHoursPerDay?.let {
                        " · %.1fh/day needed".format(Locale.US, it)
                    }.orEmpty()
                    BriefInsightRow(
                        icon = Icons.Rounded.School,
                        tint = Color(0xFF8B5CF6),
                        text = "Next exam: ${brief.nearestExamName} in ${brief.nearestExamDaysLeft}d$paceStr"
                    )
                }

                if (!brief.topTaskHeadline.isNullOrBlank()) {
                    BriefInsightRow(
                        icon = Icons.Rounded.TaskAlt,
                        tint = Color(0xFFF59E0B),
                        text = "Priority next: ${brief.topTaskHeadline}"
                    )
                }

                // Divider for 1-Tap Smart Schedule Generator
                Spacer(modifier = Modifier.height(2.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(colors.cardBorder)
                )
                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = "1-Tap Smart Schedule Builder",
                    color = colors.textPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "How many hours do you have today?",
                    color = colors.textSecondary,
                    fontSize = 11.5.sp
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(2, 4, 6, 8).forEach { hrs ->
                        val selected = abs(selectedHours - hrs.toFloat()) < 0.01f
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) colors.accentStart.copy(alpha = 0.18f) else colors.pillBg,
                            border = BorderStroke(
                                width = if (selected) 1.4.dp else 1.dp,
                                color = if (selected) colors.accentStart else colors.cardBorder
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    haptics.tick()
                                    selectedHours = hrs.toFloat()
                                    planBuiltSuccess = false
                                }
                        ) {
                            Text(
                                text = "${hrs}h",
                                color = if (selected) colors.accentStart else colors.textPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                maxLines = 1,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        }
                    }
                }

                GradientPillButton(
                    onClick = {
                        haptics.confirm()
                        val generated = StudyFlowIntelligenceEngine.generateTodaySchedule(state, selectedHours)
                        previewBlocks = generated
                        planBuiltSuccess = true
                        onBuildTodayPlan(selectedHours, generated.map { it.studyBlock })
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarToday,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Build Today's Plan (${StudyFlowUiState.formatHoursCompact(Math.round(selectedHours * 60f))})",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                if (planBuiltSuccess && previewBlocks.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.success.copy(alpha = 0.08f))
                            .border(1.dp, colors.success.copy(alpha = 0.28f), RoundedCornerShape(14.dp))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = colors.success,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Inserted ${previewBlocks.size} balanced blocks into Plan & Calendar",
                                color = colors.success,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        previewBlocks.take(4).forEach { item ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${item.slotLabel} · ${item.studyBlock.subjectName}",
                                    color = colors.textPrimary,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "${item.studyBlock.recommendedMinutes}m",
                                        color = colors.accentStart,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (item.breakAfterMinutes > 0) {
                                        Icon(
                                            imageVector = Icons.Rounded.Coffee,
                                            contentDescription = null,
                                            tint = colors.textMuted,
                                            modifier = Modifier.size(11.dp)
                                        )
                                        Text(
                                            text = "${item.breakAfterMinutes}m",
                                            color = colors.textMuted,
                                            fontSize = 10.5.sp
                                        )
                                    }
                                }
                            }
                        }
                        if (previewBlocks.size > 4) {
                            Text(
                                text = "+${previewBlocks.size - 4} more blocks added — open Plan to view all",
                                color = colors.textSecondary,
                                fontSize = 10.5.sp,
                                modifier = Modifier.clickable { onOpenPlanTab() }
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Compact quick-glance Intelligence chip for the top of PlanScreen.kt.
 */
@Composable
fun StudyFlowIntelligenceChip(
    state: StudyFlowUiState,
    onQuickBuildPlan: (Float, List<StudyBlock>) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = StudyFlowTheme.colors
    val haptics = LocalHapticsHelper.current
    val brief = remember(
        state.todayMinutes,
        state.dailyGoalMinutes,
        state.tasks,
        state.planner.targets,
        state.sessionHistory
    ) { StudyFlowIntelligenceEngine.computeBrief(state) }

    val goalHours = (state.dailyGoalMinutes / 60f).coerceIn(1f, 20f)
    val goalLabel = StudyFlowUiState.formatHoursCompact(state.dailyGoalMinutes)

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colors.cardSurface,
        border = BorderStroke(1.dp, colors.accentStart.copy(alpha = 0.28f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.accentStart.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = colors.accentStart,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Peak: ${brief.bestFocusWindowLabel}",
                    color = colors.textPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${brief.goalPercent}% daily goal · ${brief.suggestedFocusBlockMin}/${brief.suggestedBreakMin}m rhythm",
                    color = colors.textSecondary,
                    fontSize = 10.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = colors.accentStart,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable {
                        haptics.confirm()
                        val blocks = StudyFlowIntelligenceEngine.generateTodaySchedule(state, goalHours)
                        onQuickBuildPlan(goalHours, blocks.map { it.studyBlock })
                    }
            ) {
                Text(
                    text = "Build $goalLabel",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun BriefMiniStat(
    label: String,
    value: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    val colors = StudyFlowTheme.colors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(colors.pillBg)
            .border(1.dp, colors.cardBorder, RoundedCornerShape(12.dp))
            .padding(horizontal = 8.dp, vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            color = tint,
            fontSize = 15.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1
        )
        Text(
            text = label,
            color = colors.textSecondary,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun BriefInsightRow(
    icon: ImageVector,
    tint: Color,
    text: String
) {
    val colors = StudyFlowTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(15.dp)
        )
        Text(
            text = text,
            color = colors.textPrimary,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}
