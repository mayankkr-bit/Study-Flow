package com.mayank.studyflow.ui.screens

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.mayank.studyflow.data.DailyReminderState
import com.mayank.studyflow.data.FocusTaskOption
import com.mayank.studyflow.data.PlannerTarget
import com.mayank.studyflow.data.StudyFlowUiState
import com.mayank.studyflow.data.StudySessionLog
import com.mayank.studyflow.data.StudySubject
import com.mayank.studyflow.data.TaskPriority
import com.mayank.studyflow.ui.theme.GlassCard
import com.mayank.studyflow.ui.theme.GradientPillButton
import com.mayank.studyflow.ui.theme.LocalAppStrings
import com.mayank.studyflow.ui.theme.LocalHapticsHelper
import com.mayank.studyflow.ui.theme.StudyFlowTheme
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val EXAM_DOT_COLOR = Color(0xFFF43F5E)
private val TASK_DOT_COLOR = Color(0xFF34D399)
private val FOCUS_DOT_COLOR = Color(0xFF38BDF8)

/**
 * Pure Kotlin + Jetpack Compose Calendar & Exam Countdowns screen.
 * Syncs exams directly with Plan tab's `planner.targets`, tasks with Tasks tab,
 * focus sessions with Insights history, and reminders with AlarmManager via NotificationHelper.
 */
@Composable
fun CalendarScreen(
    state: StudyFlowUiState,
    onSaveTask: (existingId: String?, title: String, subjectId: String?, priority: TaskPriority, durationMinutes: Int, dueDateKey: String?) -> Unit,
    onToggleTaskCompleted: (String) -> Int,
    onFocusTask: (FocusTaskOption) -> Unit,
    onSaveExam: (existingId: String?, name: String, colorHex: Long, examDateKey: String, targetNotes: String, dailyReminderEnabled: Boolean, totalHoursNeeded: Float) -> Unit,
    onDeleteExam: (String) -> Unit,
    onUpdateDailyReminder: (enabled: Boolean, hour: Int, minute: Int) -> Unit,
    onShowToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = StudyFlowTheme.colors
    val strings = LocalAppStrings.current
    val dayFmt = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
    val todayCal = remember { Calendar.getInstance() }
    val todayKey = remember { dayFmt.format(todayCal.time) }

    var displayedYear by remember { mutableIntStateOf(todayCal.get(Calendar.YEAR)) }
    var displayedMonth by remember { mutableIntStateOf(todayCal.get(Calendar.MONTH)) }
    var selectedDayKey by remember { mutableStateOf(todayKey) }

    var showExamModal by remember { mutableStateOf(false) }
    var editingExam by remember { mutableStateOf<PlannerTarget?>(null) }
    var examModalPrefillDate by remember { mutableStateOf(todayKey) }

    var showQuickTaskModal by remember { mutableStateOf(false) }

    // Live ticker for exam countdowns (updates every 30s without unnecessary churn)
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            nowMs = System.currentTimeMillis()
        }
    }

    val examDates = remember(state.planner.targets) {
        state.planner.targets.map { it.examDateKey }.toSet()
    }
    val taskDates = remember(state.tasks) {
        state.tasks.mapNotNull { it.dueDateKey?.takeIf { d -> d.isNotBlank() } }.toSet()
    }
    val focusedDates = remember(state.insights.heatmapDays, state.sessionHistory) {
        val fromHeatmap = state.insights.heatmapDays.filter { it.minutes > 0 }.map { it.dayKey }
        val fromLogs = state.sessionHistory.map { it.dayKey }
        (fromHeatmap + fromLogs).toSet()
    }

    val dayExams = remember(state.planner.targets, selectedDayKey) {
        state.planner.targets.filter { it.examDateKey == selectedDayKey }
    }
    val dayTasks = remember(state.tasks, selectedDayKey) {
        state.tasks.filter { it.dueDateKey == selectedDayKey }
    }
    val daySessions = remember(state.sessionHistory, selectedDayKey) {
        state.sessionHistory.filter { it.dayKey == selectedDayKey }
    }
    val subjectLookup = remember(state.subjects) { state.subjects.associateBy { it.id } }

    val sortedExams = remember(state.planner.targets, todayKey) {
        state.planner.targets.sortedWith(
            compareBy<PlannerTarget> { it.examDateKey < todayKey }
                .thenBy { it.examDateKey }
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 128.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Screen Header
        item(key = "calendar_title") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp, vertical = 2.dp)
            ) {
                Text(
                    text = strings.calTitle,
                    color = colors.textPrimary,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.4).sp
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = strings.calSubtitle,
                    color = colors.textSecondary,
                    fontSize = 12.sp
                )
            }
        }

        // 0. Glowing 7-Day Streak Chain Ribbon
        item(key = "streak_chain_ribbon") {
            val cal = Calendar.getInstance()
            val last7 = (6 downTo 0).map { offset ->
                val d = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -offset) }
                val key = dayFmt.format(d.time)
                val dow = d.get(Calendar.DAY_OF_WEEK) - 1
                Triple(strings.weekdaySingle(dow), focusedDates.contains(key), offset == 0)
            }
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    last7.forEachIndexed { idx, (label, hit, isToday) ->
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            if (idx > 0 && hit && last7[idx - 1].second) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.CenterStart)
                                        .fillMaxWidth(0.5f)
                                        .height(3.dp)
                                        .background(colors.accentStart)
                                )
                            }
                            if (idx < last7.lastIndex && hit && last7[idx + 1].second) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.CenterEnd)
                                        .fillMaxWidth(0.5f)
                                        .height(3.dp)
                                        .background(colors.accentStart)
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                hit -> colors.accentStart
                                                isToday -> colors.accentStart.copy(alpha = 0.16f)
                                                else -> colors.textPrimary.copy(alpha = 0.08f)
                                            }
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        color = if (hit) Color.White else if (isToday) colors.accentStart else colors.textMuted,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 1. Interactive Monthly Calendar Card
        item(key = "monthly_calendar") {
            MonthlyCalendarCard(
                year = displayedYear,
                month = displayedMonth,
                todayKey = todayKey,
                selectedDayKey = selectedDayKey,
                examDates = examDates,
                taskDates = taskDates,
                focusedDates = focusedDates,
                onPrevMonth = {
                    if (displayedMonth == Calendar.JANUARY) {
                        displayedMonth = Calendar.DECEMBER
                        displayedYear -= 1
                    } else {
                        displayedMonth -= 1
                    }
                },
                onNextMonth = {
                    if (displayedMonth == Calendar.DECEMBER) {
                        displayedMonth = Calendar.JANUARY
                        displayedYear += 1
                    } else {
                        displayedMonth += 1
                    }
                },
                onJumpToday = {
                    val cal = Calendar.getInstance()
                    displayedYear = cal.get(Calendar.YEAR)
                    displayedMonth = cal.get(Calendar.MONTH)
                    selectedDayKey = dayFmt.format(cal.time)
                },
                onSelectDay = { key -> selectedDayKey = key }
            )
        }

        // 2. Selected Day Schedule Card
        item(key = "selected_day_schedule") {
            SelectedDayScheduleCard(
                selectedDayKey = selectedDayKey,
                dayExams = dayExams,
                dayTasks = dayTasks,
                daySessions = daySessions,
                subjectLookup = subjectLookup,
                onAddTaskForDay = { showQuickTaskModal = true },
                onAddExamForDay = {
                    editingExam = null
                    examModalPrefillDate = selectedDayKey
                    showExamModal = true
                },
                onToggleTaskCompleted = { taskId ->
                    val xp = onToggleTaskCompleted(taskId)
                    if (xp > 0) onShowToast("${strings.tasksCompleted}! +$xp XP")
                },
                onFocusTask = { task ->
                    onFocusTask(task)
                    onShowToast(strings.commonFocus)
                }
            )
        }

        // 3. Live Exam Countdowns Section Header
        item(key = "exams_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.calLiveCountdowns,
                        color = colors.textPrimary,
                        fontSize = 16.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${sortedExams.size}",
                        color = colors.textSecondary,
                        fontSize = 11.5.sp
                    )
                }
                GradientPillButton(
                    onClick = {
                        editingExam = null
                        examModalPrefillDate = selectedDayKey
                        showExamModal = true
                    },
                    horizontalPadding = 14.dp,
                    verticalPadding = 9.dp
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = strings.calAddExamBtn,
                        color = Color.White,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        if (sortedExams.isEmpty()) {
            item(key = "exams_empty") {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(colors.pillActiveBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.School,
                                contentDescription = null,
                                tint = colors.accentStart,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Text(
                            text = strings.calNoExamsTitle,
                            color = colors.textPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = strings.calNoExamsBody,
                            color = colors.textSecondary,
                            fontSize = 12.5.sp,
                            lineHeight = 18.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        GradientPillButton(
                            onClick = {
                                editingExam = null
                                examModalPrefillDate = selectedDayKey
                                showExamModal = true
                            },
                            horizontalPadding = 18.dp,
                            verticalPadding = 10.dp
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = strings.calAddExamBtn,
                                color = Color.White,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        } else {
            items(
                items = sortedExams,
                key = { "exam_${it.id}" }
            ) { exam ->
                ExamCountdownCard(
                    exam = exam,
                    nowMs = nowMs,
                    onEdit = {
                        editingExam = exam
                        examModalPrefillDate = exam.examDateKey
                        showExamModal = true
                    },
                    onDelete = {
                        onDeleteExam(exam.id)
                        onShowToast(strings.commonDelete)
                    }
                )
            }
        }

        // 4. Smart Daily Reminders Card
        item(key = "smart_daily_reminders") {
            SmartDailyRemindersCard(
                reminder = state.dailyReminder,
                alertsPermissionGranted = state.alertsEnabled,
                onUpdateReminder = onUpdateDailyReminder,
                onShowToast = onShowToast
            )
        }
    }

    if (showExamModal) {
        ExamEditorDialog(
            existingExam = editingExam,
            initialDateKey = examModalPrefillDate,
            onDismiss = { showExamModal = false },
            onSave = { name, colorHex, dateKey, notes, reminderOn, hoursNeeded ->
                onSaveExam(editingExam?.id, name, colorHex, dateKey, notes, reminderOn, hoursNeeded)
                showExamModal = false
                onShowToast(strings.commonSave)
            }
        )
    }

    if (showQuickTaskModal) {
        QuickDayTaskDialog(
            dueDateKey = selectedDayKey,
            subjects = state.subjects,
            onDismiss = { showQuickTaskModal = false },
            onSave = { title, subjectId, duration ->
                onSaveTask(null, title, subjectId, TaskPriority.MEDIUM, duration, selectedDayKey)
                showQuickTaskModal = false
                onShowToast(strings.commonSave)
            }
        )
    }
}

// ---------------------------------------------------------------------------
// 1. Interactive Monthly Calendar Card
// ---------------------------------------------------------------------------

@Composable
private fun MonthlyCalendarCard(
    year: Int,
    month: Int,
    todayKey: String,
    selectedDayKey: String,
    examDates: Set<String>,
    taskDates: Set<String>,
    focusedDates: Set<String>,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onJumpToday: () -> Unit,
    onSelectDay: (String) -> Unit
) {
    val colors = StudyFlowTheme.colors
    val strings = LocalAppStrings.current
    val haptics = LocalHapticsHelper.current
    val dayFmt = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }

    val monthTitle = remember(year, month, strings) {
        "${strings.monthName(month)} $year"
    }

    // Build 6x7 (or 5x7) grid cells (null for leading/trailing blanks)
    val cells = remember(year, month) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val firstDayOffset = cal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val result = mutableListOf<Pair<Int, String>?>()
        repeat(firstDayOffset) { result.add(null) }
        for (d in 1..daysInMonth) {
            cal.set(Calendar.DAY_OF_MONTH, d)
            result.add(d to dayFmt.format(cal.time))
        }
        while (result.size % 7 != 0) result.add(null)
        result
    }

    val weekdays = strings.calWeekdaysSingle

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        elevated = true
    ) {
        // Month Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(colors.pillActiveBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = null,
                        tint = colors.accentStart,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = monthTitle,
                    color = colors.textPrimary,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable {
                            haptics.tick()
                            onJumpToday()
                        },
                    shape = RoundedCornerShape(50),
                    color = colors.pillBg,
                    border = BorderStroke(1.dp, colors.cardBorder)
                ) {
                    Text(
                        text = strings.commonToday,
                        color = colors.accentStart,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                MonthArrowButton(icon = Icons.Rounded.ChevronLeft, desc = strings.commonSkip, onClick = onPrevMonth)
                MonthArrowButton(icon = Icons.Rounded.ChevronRight, desc = strings.commonNext, onClick = onNextMonth)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Su–Sa weekday row
        Row(modifier = Modifier.fillMaxWidth()) {
            weekdays.forEach { wd ->
                Text(
                    text = wd,
                    color = colors.textSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // 7-column day grid
        val rows = cells.chunked(7)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            rows.forEach { week ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    week.forEach { entry ->
                        if (entry == null) {
                            Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                        } else {
                            val (dayNum, dayKey) = entry
                            val isSelected = dayKey == selectedDayKey
                            val isToday = dayKey == todayKey
                            val hasExam = examDates.contains(dayKey)
                            val hasTask = taskDates.contains(dayKey)
                            val hasFocus = focusedDates.contains(dayKey)

                            val bgColor by animateColorAsState(
                                targetValue = when {
                                    isSelected -> colors.accentStart.copy(alpha = 0.22f)
                                    isToday -> colors.pillBg
                                    else -> Color.Transparent
                                },
                                animationSpec = tween(160),
                                label = "calDayBg"
                            )
                            val ringColor by animateColorAsState(
                                targetValue = when {
                                    isSelected -> colors.accentStart
                                    isToday -> colors.textSecondary.copy(alpha = 0.45f)
                                    else -> Color.Transparent
                                },
                                animationSpec = tween(160),
                                label = "calDayRing"
                            )

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(bgColor)
                                    .border(
                                        width = if (isSelected) 1.5.dp else if (isToday) 1.dp else 0.dp,
                                        color = ringColor,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .clickable {
                                        haptics.tick()
                                        onSelectDay(dayKey)
                                    },
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = "$dayNum",
                                    color = when {
                                        isSelected -> colors.accentStart
                                        isToday -> colors.textPrimary
                                        else -> colors.textPrimary.copy(alpha = 0.88f)
                                    },
                                    fontSize = 12.5.sp,
                                    fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.height(5.dp)
                                ) {
                                    if (hasExam) {
                                        Box(
                                            modifier = Modifier
                                                .size(4.5.dp)
                                                .clip(CircleShape)
                                                .background(EXAM_DOT_COLOR)
                                        )
                                    }
                                    if (hasTask) {
                                        Box(
                                            modifier = Modifier
                                                .size(4.5.dp)
                                                .clip(CircleShape)
                                                .background(TASK_DOT_COLOR)
                                        )
                                    }
                                    if (hasFocus) {
                                        Box(
                                            modifier = Modifier
                                                .size(4.5.dp)
                                                .clip(CircleShape)
                                                .background(FOCUS_DOT_COLOR)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        // Clean legend row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            CalendarLegendItem(color = EXAM_DOT_COLOR, label = strings.calLegendExam)
            Text(text = "  ·  ", color = colors.textSecondary, fontSize = 11.sp)
            CalendarLegendItem(color = TASK_DOT_COLOR, label = strings.calLegendTask)
            Text(text = "  ·  ", color = colors.textSecondary, fontSize = 11.sp)
            CalendarLegendItem(color = FOCUS_DOT_COLOR, label = strings.calLegendFocused)
        }
    }
}

@Composable
private fun MonthArrowButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    desc: String,
    onClick: () -> Unit
) {
    val colors = StudyFlowTheme.colors
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(colors.pillBg)
            .border(1.dp, colors.cardBorder, CircleShape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = desc,
            tint = colors.textPrimary,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun CalendarLegendItem(color: Color, label: String) {
    val colors = StudyFlowTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            color = colors.textSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

// ---------------------------------------------------------------------------
// 2. Selected Day Schedule Card
// ---------------------------------------------------------------------------

@Composable
private fun SelectedDayScheduleCard(
    selectedDayKey: String,
    dayExams: List<PlannerTarget>,
    dayTasks: List<FocusTaskOption>,
    daySessions: List<StudySessionLog>,
    subjectLookup: Map<String, StudySubject>,
    onAddTaskForDay: () -> Unit,
    onAddExamForDay: () -> Unit,
    onToggleTaskCompleted: (String) -> Unit,
    onFocusTask: (FocusTaskOption) -> Unit
) {
    val colors = StudyFlowTheme.colors
    val strings = LocalAppStrings.current
    val haptics = LocalHapticsHelper.current
    val dateLabel = remember(selectedDayKey) { formatCalendarDateLong(selectedDayKey) }
    val isEmpty = dayExams.isEmpty() && dayTasks.isEmpty() && daySessions.isEmpty()
    val timeFmt = remember { SimpleDateFormat("h:mm a", Locale.getDefault()) }

    GlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = strings.calScheduleTitle,
                    color = colors.textSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = dateLabel,
                    color = colors.textPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable {
                            haptics.tick()
                            onAddTaskForDay()
                        },
                    shape = RoundedCornerShape(50),
                    color = TASK_DOT_COLOR.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, TASK_DOT_COLOR.copy(alpha = 0.38f))
                ) {
                    Text(
                        text = strings.calAddTaskBtn,
                        color = TASK_DOT_COLOR,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable {
                            haptics.tick()
                            onAddExamForDay()
                        },
                    shape = RoundedCornerShape(50),
                    color = EXAM_DOT_COLOR.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, EXAM_DOT_COLOR.copy(alpha = 0.38f))
                ) {
                    Text(
                        text = strings.calAddExamBtn,
                        color = EXAM_DOT_COLOR,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (isEmpty) {
            Text(
                text = strings.calNothingScheduledFmt.format(dateLabel),
                color = colors.textSecondary,
                fontSize = 12.5.sp,
                lineHeight = 18.sp
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                // Exams on selected date
                dayExams.forEach { exam ->
                    val c = Color(exam.colorHex)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(EXAM_DOT_COLOR.copy(alpha = 0.10f))
                            .border(1.dp, EXAM_DOT_COLOR.copy(alpha = 0.28f), RoundedCornerShape(14.dp))
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(c)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = exam.name,
                                color = colors.textPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = exam.targetNotes.ifBlank { strings.planExamDate },
                                color = colors.textSecondary,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = EXAM_DOT_COLOR.copy(alpha = 0.18f)
                        ) {
                            Text(
                                text = strings.calLegendExam,
                                color = EXAM_DOT_COLOR,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                // Tasks scheduled on selected date
                dayTasks.forEach { task ->
                    val sub = task.subjectId?.let { subjectLookup[it] }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.pillBg)
                            .border(1.dp, colors.cardBorder, RoundedCornerShape(14.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                            .alpha(if (task.completed) 0.68f else 1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(if (task.completed) TASK_DOT_COLOR else Color.Transparent)
                                .border(
                                    width = 1.5.dp,
                                    color = if (task.completed) TASK_DOT_COLOR else colors.textSecondary.copy(alpha = 0.55f),
                                    shape = CircleShape
                                )
                                .clickable { onToggleTaskCompleted(task.id) },
                            contentAlignment = Alignment.Center
                        ) {
                            if (task.completed) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = strings.commonDone,
                                    tint = Color.White,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = task.title,
                                color = colors.textPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${task.durationMinutes}${strings.commonMinShort}" + (if (sub != null) " · ${sub.name}" else ""),
                                color = colors.textSecondary,
                                fontSize = 11.sp
                            )
                        }
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { onFocusTask(task) },
                            shape = RoundedCornerShape(50),
                            color = colors.pillActiveBg,
                            border = BorderStroke(1.dp, colors.accentStart.copy(alpha = 0.4f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = strings.commonFocus,
                                    tint = colors.accentStart,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = strings.commonFocus,
                                    color = colors.accentStart,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }

                // Logged focus sessions on selected date
                daySessions.forEach { sess ->
                    val sColor = sess.subjectColorHex?.let { Color(it) } ?: FOCUS_DOT_COLOR
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(FOCUS_DOT_COLOR.copy(alpha = 0.08f))
                            .border(1.dp, FOCUS_DOT_COLOR.copy(alpha = 0.22f), RoundedCornerShape(14.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Timer,
                            contentDescription = null,
                            tint = sColor,
                            modifier = Modifier.size(15.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = sess.taskTitle?.takeIf { it.isNotBlank() } ?: sess.subjectName ?: strings.fsTitleFocus,
                                color = colors.textPrimary,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (sess.timestampMs > 0L) timeFmt.format(Date(sess.timestampMs)) else sess.dayKey,
                                color = colors.textSecondary,
                                fontSize = 10.5.sp
                            )
                        }
                        Text(
                            text = StudyFlowUiState.formatMinutesCompact(sess.durationMinutes),
                            color = FOCUS_DOT_COLOR,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 3. Live Exam Countdown Card
// ---------------------------------------------------------------------------

@Composable
private fun ExamCountdownCard(
    exam: PlannerTarget,
    nowMs: Long,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = StudyFlowTheme.colors
    val strings = LocalAppStrings.current
    val subColor = Color(exam.colorHex)

    val countdown = remember(exam.examDateKey, nowMs) {
        computeCountdown(exam.examDateKey, nowMs)
    }
    val phaseLabel: String
    val phaseColor: Color
    when {
        countdown.isPast -> {
            phaseLabel = strings.calPhasePassed
            phaseColor = colors.textSecondary
        }
        countdown.days == 0L -> {
            phaseLabel = strings.calPhaseToday
            phaseColor = colors.danger
        }
        countdown.days == 1L -> {
            phaseLabel = strings.calPhaseTomorrow
            phaseColor = colors.danger
        }
        else -> {
            phaseLabel = strings.calPhaseUpcoming
            phaseColor = if (countdown.days <= 14L) colors.warning else colors.success
        }
    }

    val animatedProgress by animateFloatAsState(
        targetValue = exam.progressFraction,
        animationSpec = tween(520, easing = FastOutSlowInEasing),
        label = "examPrepProgress"
    )

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        contentPadding = PaddingValues(14.dp)
    ) {
        // Phase banner + Edit/Delete
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = phaseColor.copy(alpha = 0.15f),
                    border = BorderStroke(1.dp, phaseColor.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = phaseLabel,
                        color = phaseColor,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
                if (exam.dailyReminderEnabled) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = strings.calReminderActive,
                        tint = colors.accentStart,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .clickable { onEdit() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = strings.calEditExam, tint = colors.textSecondary, modifier = Modifier.size(15.dp))
                }
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .clickable { onDelete() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Delete, contentDescription = strings.calDeleteExam, tint = colors.danger.copy(alpha = 0.85f), modifier = Modifier.size(15.dp))
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Exam title + Date
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(subColor)
            )
            Text(
                text = exam.name,
                color = colors.textPrimary,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = formatCalendarDateShort(exam.examDateKey),
                color = colors.textSecondary,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium
            )
        }

        if (exam.targetNotes.isNotBlank()) {
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = exam.targetNotes,
                color = colors.textSecondary,
                fontSize = 11.5.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Live Countdown Tiles (Days · Hours · Mins)
        if (!countdown.isPast) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CountdownUnitTile(value = "${countdown.days}", label = strings.commonDays, accent = subColor, modifier = Modifier.weight(1f))
                CountdownUnitTile(value = "%02d".format(countdown.hours), label = strings.commonHours, accent = colors.textPrimary, modifier = Modifier.weight(1f))
                CountdownUnitTile(value = "%02d".format(countdown.minutes), label = strings.commonMins, accent = colors.textPrimary, modifier = Modifier.weight(1f))
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        // Prep Progress bar synced with Plan tab
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = strings.calPrepProgress,
                color = colors.textSecondary,
                fontSize = 10.5.sp
            )
            Text(
                text = "${(exam.progressFraction * 100).toInt()}%",
                color = subColor,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(50))
                .background(colors.pillBg)
        ) {
            if (animatedProgress > 0.005f) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(animatedProgress.coerceAtLeast(0.03f))
                        .clip(RoundedCornerShape(50))
                        .background(Brush.horizontalGradient(listOf(subColor, subColor.copy(alpha = 0.65f))))
                )
            }
        }
    }
}

@Composable
private fun CountdownUnitTile(
    value: String,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val colors = StudyFlowTheme.colors
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = colors.pillBg,
        border = BorderStroke(1.dp, colors.cardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                color = accent,
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = label,
                color = colors.textSecondary,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

// ---------------------------------------------------------------------------
// 4. Smart Daily Reminders Card
// ---------------------------------------------------------------------------

@Composable
private fun SmartDailyRemindersCard(
    reminder: DailyReminderState,
    alertsPermissionGranted: Boolean,
    onUpdateReminder: (enabled: Boolean, hour: Int, minute: Int) -> Unit,
    onShowToast: (String) -> Unit
) {
    val colors = StudyFlowTheme.colors
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val friendlyTime = remember(reminder.hour, reminder.minute) {
        formatFriendlyTime(reminder.hour, reminder.minute)
    }

    GlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (reminder.enabled) colors.pillActiveBg else colors.pillBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (reminder.enabled) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsOff,
                        contentDescription = null,
                        tint = if (reminder.enabled) colors.accentStart else colors.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column {
                    Text(
                        text = strings.calSmartReminder,
                        color = colors.textPrimary,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (reminder.enabled) strings.calReminderActive else strings.headerAlertsOff,
                        color = colors.textSecondary,
                        fontSize = 11.5.sp
                    )
                }
            }
            Switch(
                checked = reminder.enabled,
                onCheckedChange = { enabled ->
                    onUpdateReminder(enabled, reminder.hour, reminder.minute)
                    onShowToast(if (enabled) strings.calReminderActive else strings.headerAlertsOff)
                },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = colors.accentStart,
                    uncheckedThumbColor = colors.textSecondary,
                    uncheckedTrackColor = colors.pillBg
                )
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable {
                    TimePickerDialog(
                        context,
                        { _, hourOfDay, minute ->
                            onUpdateReminder(true, hourOfDay, minute)
                            onShowToast("Reminder time updated to ${formatFriendlyTime(hourOfDay, minute)}")
                        },
                        reminder.hour,
                        reminder.minute,
                        false
                    ).show()
                },
            shape = RoundedCornerShape(14.dp),
            color = colors.pillBg,
            border = BorderStroke(1.dp, colors.cardBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = colors.accentStart,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = strings.calReminderTime,
                        color = colors.textSecondary,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                Text(
                    text = friendlyTime,
                    color = colors.textPrimary,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Dialogs: Add/Edit Exam & Quick Task for Selected Day
// ---------------------------------------------------------------------------

@Composable
private fun ExamEditorDialog(
    existingExam: PlannerTarget?,
    initialDateKey: String,
    onDismiss: () -> Unit,
    onSave: (name: String, colorHex: Long, examDateKey: String, targetNotes: String, dailyReminderEnabled: Boolean, totalHoursNeeded: Float) -> Unit
) {
    val colors = StudyFlowTheme.colors
    val strings = LocalAppStrings.current
    val context = LocalContext.current

    var name by remember(existingExam) { mutableStateOf(existingExam?.name.orEmpty()) }
    var colorHex by remember(existingExam) {
        mutableLongStateOf(existingExam?.colorHex ?: StudyFlowUiState.SUBJECT_PALETTE[0])
    }
    var examDateKey by remember(existingExam, initialDateKey) {
        mutableStateOf(existingExam?.examDateKey ?: initialDateKey)
    }
    var studyHoursText by remember(existingExam) {
        val initialHrs = existingExam?.totalHoursNeeded ?: 12f
        val formatted = if (initialHrs % 1f == 0f) initialHrs.toInt().toString() else initialHrs.toString()
        mutableStateOf(formatted)
    }
    var notes by remember(existingExam) { mutableStateOf(existingExam?.targetNotes.orEmpty()) }
    var dailyReminderOn by remember(existingExam) { mutableStateOf(existingExam?.dailyReminderEnabled ?: true) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .widthIn(max = 420.dp),
            shape = RoundedCornerShape(24.dp),
            elevated = true
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (existingExam == null) strings.calAddExamBtn else strings.calEditExam,
                        color = colors.textPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(colors.pillBg)
                            .clickable { onDismiss() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = strings.commonClose, tint = colors.textSecondary, modifier = Modifier.size(16.dp))
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 36) name = it },
                    label = { Text(strings.calLegendExam) },
                    placeholder = { Text(strings.timerSubjectPlaceholder) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = calendarTextFieldColors()
                )

                // Color Tag Row
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(strings.timerPickColor, color = colors.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StudyFlowUiState.SUBJECT_PALETTE.forEach { hex ->
                            val picked = hex == colorHex
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(Color(hex))
                                    .border(
                                        width = if (picked) 2.5.dp else 0.dp,
                                        color = if (picked) Color.White else Color.Transparent,
                                        shape = CircleShape
                                    )
                                    .clickable { colorHex = hex }
                            )
                        }
                    }
                }

                // Exam Date Picker
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(strings.planExamDate, color = colors.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                val cal = Calendar.getInstance()
                                try {
                                    SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(examDateKey)?.let { cal.time = it }
                                } catch (_: Exception) {
                                }
                                DatePickerDialog(
                                    context,
                                    { _, y, m, d ->
                                        val picked = Calendar.getInstance().apply { set(y, m, d, 12, 0, 0) }
                                        examDateKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(picked.time)
                                    },
                                    cal.get(Calendar.YEAR),
                                    cal.get(Calendar.MONTH),
                                    cal.get(Calendar.DAY_OF_MONTH)
                                ).show()
                            },
                        shape = RoundedCornerShape(14.dp),
                        color = colors.pillBg,
                        border = BorderStroke(1.dp, colors.cardBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.CalendarToday, contentDescription = null, tint = colors.accentStart, modifier = Modifier.size(16.dp))
                            Text(
                                text = formatCalendarDateLong(examDateKey),
                                color = colors.textPrimary,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                // Target Study Hours Picker
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Study hours target",
                        color = colors.textSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    OutlinedTextField(
                        value = studyHoursText,
                        onValueChange = { raw ->
                            val filtered = raw.filter { it.isDigit() || it == '.' }
                            if (filtered.count { it == '.' } <= 1 && filtered.length <= 5) {
                                studyHoursText = filtered
                            }
                        },
                        label = { Text("Total hours (1–500)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = calendarTextFieldColors()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(5, 12, 20, 40, 60).forEach { preset ->
                            val selected = studyHoursText.toFloatOrNull()?.toInt() == preset
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { studyHoursText = preset.toString() },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) colors.accentStart.copy(alpha = 0.2f) else colors.pillBg,
                                border = BorderStroke(1.dp, if (selected) colors.accentStart else colors.cardBorder)
                            ) {
                                Text(
                                    text = "${preset}h",
                                    color = if (selected) colors.accentStart else colors.textSecondary,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                // Optional Target Score / Notes
                OutlinedTextField(
                    value = notes,
                    onValueChange = { if (it.length <= 160) notes = it },
                    label = { Text(strings.calNotesLabel) },
                    placeholder = { Text(strings.calNotesPlaceholder) },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = calendarTextFieldColors()
                )

                // Daily reminder toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(strings.calSmartReminder, color = colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Text(strings.calReminderActive, color = colors.textSecondary, fontSize = 11.sp)
                    }
                    Switch(
                        checked = dailyReminderOn,
                        onCheckedChange = { dailyReminderOn = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = colors.accentStart,
                            uncheckedThumbColor = colors.textSecondary,
                            uncheckedTrackColor = colors.pillBg
                        )
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))
                val parsedHours = studyHoursText.toFloatOrNull()?.coerceIn(1f, 500f) ?: 12f
                GradientPillButton(
                    enabled = name.isNotBlank(),
                    onClick = { onSave(name.trim(), colorHex, examDateKey, notes.trim(), dailyReminderOn, parsedHours) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = strings.commonSave,
                        color = Color.White,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickDayTaskDialog(
    dueDateKey: String,
    subjects: List<StudySubject>,
    onDismiss: () -> Unit,
    onSave: (title: String, subjectId: String?, durationMinutes: Int) -> Unit
) {
    val colors = StudyFlowTheme.colors
    val strings = LocalAppStrings.current
    var title by remember { mutableStateOf("") }
    var selectedSubjectId by remember { mutableStateOf<String?>(null) }
    var durationMinutes by remember { mutableIntStateOf(25) }

    Dialog(onDismissRequest = onDismiss) {
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 360.dp),
            shape = RoundedCornerShape(24.dp),
            elevated = true
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(strings.tasksNewTask, color = colors.textPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        Text(formatCalendarDateShort(dueDateKey), color = colors.textSecondary, fontSize = 11.5.sp)
                    }
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(colors.pillBg)
                            .clickable { onDismiss() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = strings.commonClose, tint = colors.textSecondary, modifier = Modifier.size(16.dp))
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 60) title = it },
                    placeholder = { Text(strings.timerTaskTitlePlaceholder) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = calendarTextFieldColors()
                )
                if (subjects.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        subjects.forEach { sub ->
                            val picked = selectedSubjectId == sub.id
                            val sColor = Color(sub.colorHex)
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable { selectedSubjectId = if (picked) null else sub.id },
                                shape = RoundedCornerShape(50),
                                color = if (picked) sColor.copy(alpha = 0.22f) else colors.pillBg,
                                border = BorderStroke(1.dp, if (picked) sColor else colors.cardBorder)
                            ) {
                                Text(
                                    text = sub.name,
                                    color = if (picked) sColor else colors.textSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(25, 45, 60).forEach { m ->
                        val picked = durationMinutes == m
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(50))
                                .clickable { durationMinutes = m },
                            shape = RoundedCornerShape(50),
                            color = if (picked) colors.pillActiveBg else colors.pillBg,
                            border = BorderStroke(1.dp, if (picked) colors.accentStart else colors.cardBorder)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 7.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "$m${strings.commonMinShort}",
                                    color = if (picked) colors.accentStart else colors.textSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
                GradientPillButton(
                    enabled = title.isNotBlank(),
                    onClick = { onSave(title.trim(), selectedSubjectId, durationMinutes) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Event, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                    Text(strings.commonAdd, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun calendarTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = StudyFlowTheme.colors.accentStart,
    unfocusedBorderColor = StudyFlowTheme.colors.cardBorder,
    focusedTextColor = StudyFlowTheme.colors.textPrimary,
    unfocusedTextColor = StudyFlowTheme.colors.textPrimary,
    focusedLabelColor = StudyFlowTheme.colors.accentStart,
    unfocusedLabelColor = StudyFlowTheme.colors.textSecondary,
    cursorColor = StudyFlowTheme.colors.accentStart,
    focusedContainerColor = StudyFlowTheme.colors.pillBg,
    unfocusedContainerColor = StudyFlowTheme.colors.pillBg
)

private data class CountdownParts(
    val days: Long,
    val hours: Long,
    val minutes: Long,
    val isPast: Boolean
)

private fun computeCountdown(examDateKey: String, nowMs: Long): CountdownParts {
    return try {
        val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(examDateKey) ?: return CountdownParts(0, 0, 0, false)
        val targetCal = Calendar.getInstance().apply {
            time = parsed
            set(Calendar.HOUR_OF_DAY, 9)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val diff = targetCal.timeInMillis - nowMs
        if (diff <= 0L) {
            CountdownParts(0, 0, 0, isPast = diff < -86_400_000L)
        } else {
            val totalMins = diff / 60_000L
            val days = totalMins / (60L * 24L)
            val hours = (totalMins % (60L * 24L)) / 60L
            val mins = totalMins % 60L
            CountdownParts(days, hours, mins, isPast = false)
        }
    } catch (_: Exception) {
        CountdownParts(0, 0, 0, false)
    }
}

private fun formatCalendarDateShort(dayKey: String): String {
    return try {
        val d = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(dayKey) ?: return dayKey
        SimpleDateFormat("MMM d", Locale.US).format(d)
    } catch (_: Exception) {
        dayKey
    }
}

private fun formatCalendarDateLong(dayKey: String): String {
    return try {
        val d = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(dayKey) ?: return dayKey
        SimpleDateFormat("MMM d, yyyy", Locale.US).format(d)
    } catch (_: Exception) {
        dayKey
    }
}

private fun formatFriendlyTime(hour24: Int, minute: Int): String {
    val cal = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, hour24.coerceIn(0, 23))
        set(Calendar.MINUTE, minute.coerceIn(0, 59))
    }
    return SimpleDateFormat("h:mm a", Locale.getDefault()).format(cal.time)
}
