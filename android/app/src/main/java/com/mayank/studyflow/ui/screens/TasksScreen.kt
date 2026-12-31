package com.mayank.studyflow.ui.screens

import android.app.DatePickerDialog
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.mayank.studyflow.data.FocusTaskOption
import com.mayank.studyflow.data.StudyFlowUiState
import com.mayank.studyflow.data.StudySubject
import com.mayank.studyflow.data.SubTaskItem
import com.mayank.studyflow.data.TaskFilter
import com.mayank.studyflow.data.TaskPriority
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.rememberUpdatedState
import com.mayank.studyflow.ui.components.EmptyStateKind
import com.mayank.studyflow.ui.components.MinimalEmptyStateArt
import com.mayank.studyflow.ui.components.PomodoroDotsRow
import com.mayank.studyflow.ui.theme.GlassCard
import com.mayank.studyflow.ui.theme.GradientPillButton
import com.mayank.studyflow.ui.theme.LocalAppStrings
import com.mayank.studyflow.ui.theme.LocalHapticsHelper
import com.mayank.studyflow.ui.theme.StudyFlowTheme
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * Pure Kotlin + Jetpack Compose Tasks screen for StudyFlow.
 * Replaces all placeholder cards with Daily Study Goal, Quick Log +15m, Filter Bar,
 * full Task CRUD with inline subject creation, XP completion toggle, and direct Focus launch.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TasksScreen(
    state: StudyFlowUiState,
    onUpdateGoalTitle: (String) -> Unit,
    onLogQuickMinutes: (Int) -> Unit,
    onSaveTask: (existingId: String?, title: String, subjectId: String?, priority: TaskPriority, durationMinutes: Int, dueDateKey: String?) -> Unit,
    onSaveTaskFull: ((existingId: String?, title: String, subjectId: String?, priority: TaskPriority, durationMinutes: Int, dueDateKey: String?, estimatedPomodoros: Int, isHalfTime: Boolean, subTasks: List<SubTaskItem>, notes: String) -> Unit)? = null,
    onToggleTaskCompleted: (String) -> Int,
    onDeleteTask: (String) -> Unit,
    onRestoreTask: (FocusTaskOption) -> Unit = {},
    onFocusTask: (FocusTaskOption) -> Unit,
    onAddSubject: (String, Long) -> Unit,
    onShowToast: (String) -> Unit,
    onTogglePinTop3Task: (String) -> Boolean = { false },
    quickAddFocusTrigger: Int = 0,
    modifier: Modifier = Modifier
) {
    val colors = StudyFlowTheme.colors
    val strings = LocalAppStrings.current
    val haptics = LocalHapticsHelper.current
    val quickAddFocusRequester = remember { FocusRequester() }
    var selectedFilter by remember { mutableStateOf(TaskFilter.ALL) }
    var selectedSubjectFilter by remember { mutableStateOf<String?>(null) }
    var showGoalEditDialog by remember { mutableStateOf(false) }
    var taskModalOpen by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<FocusTaskOption?>(null) }

    LaunchedEffect(quickAddFocusTrigger) {
        if (quickAddFocusTrigger > 0) {
            delay(180L)
            runCatching { quickAddFocusRequester.requestFocus() }
        }
    }

    // 1-tap inline Quick-Add state
    var quickTitle by remember { mutableStateOf("") }
    var quickDuration by remember { mutableIntStateOf(25) }
    var quickDateOffset by remember { mutableIntStateOf(0) } // 0 = Today, 1 = Tomorrow
    var quickPriority by remember { mutableStateOf(TaskPriority.MEDIUM) }

    // Inline Undo delete banner state
    var recentlyDeletedTask by remember { mutableStateOf<FocusTaskOption?>(null) }
    LaunchedEffect(recentlyDeletedTask) {
        if (recentlyDeletedTask != null) {
            delay(4_500L)
            recentlyDeletedTask = null
        }
    }

    val submitQuickAdd = {
        val clean = quickTitle.trim()
        if (clean.isNotEmpty()) {
            haptics.confirm()
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, quickDateOffset) }
            val dueKey = fmt.format(cal.time)
            onSaveTask(null, clean, selectedSubjectFilter, quickPriority, quickDuration, dueKey)
            quickTitle = ""
            onShowToast(strings.commonSave)
        }
    }

    val pendingCount = remember(state.tasks) { state.tasks.count { !it.completed } }
    val subjectLookup = remember(state.subjects) { state.subjects.associateBy { it.id } }

    val filteredTasks = remember(state.tasks, selectedFilter, selectedSubjectFilter) {
        state.tasks.filter { task ->
            val statusOk = when (selectedFilter) {
                TaskFilter.ALL -> true
                TaskFilter.ACTIVE -> !task.completed
                TaskFilter.DONE -> task.completed
            }
            val subjectOk = selectedSubjectFilter == null || task.subjectId == selectedSubjectFilter
            statusOk && subjectOk
        }
    }

    val pinnedIds = state.personalization.pinnedTop3TaskIds
    val pinnedTasks = remember(state.tasks, pinnedIds) {
        state.tasks.filter { pinnedIds.contains(it.id) }.take(3)
    }

    Box(modifier = modifier.fillMaxSize()) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 128.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 0. "Today's Top 3" Focus Shelf
        item(key = "top3_focus_shelf") {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(colors.accentStart.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Star,
                                    contentDescription = null,
                                    tint = colors.accentStart,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = strings.tasksTop3Title,
                                    color = colors.textPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = strings.tasksTop3Sub,
                                    color = colors.textSecondary,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Text(
                            text = "${pinnedTasks.size} / 3",
                            color = colors.accentStart,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    if (pinnedTasks.isEmpty()) {
                        Text(
                            text = strings.tasksTop3Empty,
                            color = colors.textMuted,
                            fontSize = 12.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else {
                        pinnedTasks.forEach { pt ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.accentStart.copy(alpha = if (colors.isLight) 0.07f else 0.14f))
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (pt.completed) Icons.Rounded.Check else Icons.Rounded.Star,
                                    contentDescription = null,
                                    tint = if (pt.completed) colors.success else colors.accentStart,
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clickable {
                                            haptics.tick()
                                            onTogglePinTop3Task(pt.id)
                                        }
                                )
                                Text(
                                    text = pt.title,
                                    color = if (pt.completed) colors.textSecondary else colors.textPrimary,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    textDecoration = if (pt.completed) TextDecoration.LineThrough else TextDecoration.None,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = colors.accentStart,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            haptics.confirm()
                                            onFocusTask(pt)
                                        }
                                ) {
                                    Text(
                                        text = strings.tasksSwipeStartFocus,
                                        color = Color.White,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 1. Daily Study Goal Card
        item(key = "daily_goal_card") {
            DailyStudyGoalCard(
                goalTitle = state.dailyGoalTitle,
                todayMinutes = state.todayMinutes,
                dailyGoalMinutes = state.dailyGoalMinutes,
                dailyGoalPercent = state.dailyGoalPercent,
                onEditTitle = { showGoalEditDialog = true },
                onLogQuick15 = {
                    onLogQuickMinutes(15)
                    onShowToast(strings.tasksQuickLoggedToast)
                }
            )
        }

        // 2. Inline 1-Tap Quick-Add Bar & Filter Bar
        item(key = "tasks_quick_add") {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                contentPadding = PaddingValues(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = quickTitle,
                            onValueChange = { if (it.length <= 60) quickTitle = it },
                            placeholder = {
                                Text(
                                    text = strings.tasksQuickAddHint,
                                    color = colors.textSecondary,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { submitQuickAdd() }),
                            shape = RoundedCornerShape(16.dp),
                            colors = studyFlowTextFieldColors(),
                            modifier = Modifier
                                .weight(1f)
                                .focusRequester(quickAddFocusRequester)
                        )
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(colors.accentStart, colors.accentMid, colors.accentEnd)
                                    )
                                )
                                .clickable {
                                    if (quickTitle.isNotBlank()) {
                                        submitQuickAdd()
                                    } else {
                                        haptics.tick()
                                        editingTask = null
                                        taskModalOpen = true
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = strings.tasksNewTask,
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    // Compact 1-tap optional chips: duration, date, priority dot
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf(25, 45, 60).forEach { mins ->
                            val active = quickDuration == mins
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable {
                                        haptics.tick()
                                        quickDuration = mins
                                    },
                                shape = RoundedCornerShape(50),
                                color = if (active) colors.pillActiveBg else colors.pillBg,
                                border = BorderStroke(1.dp, if (active) colors.accentStart else colors.cardBorder)
                            ) {
                                Text(
                                    text = "${mins}${strings.commonMinShort}",
                                    color = if (active) colors.accentStart else colors.textSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                )
                            }
                        }

                        listOf(0 to strings.commonToday, 1 to strings.tasksTomorrow).forEach { (offset, label) ->
                            val active = quickDateOffset == offset
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable {
                                        haptics.tick()
                                        quickDateOffset = offset
                                    },
                                shape = RoundedCornerShape(50),
                                color = if (active) colors.accentEnd.copy(alpha = 0.18f) else colors.pillBg,
                                border = BorderStroke(1.dp, if (active) colors.accentEnd else colors.cardBorder)
                            ) {
                                Text(
                                    text = label,
                                    color = if (active) colors.textPrimary else colors.textSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                )
                            }
                        }

                        TaskPriority.entries.forEach { prio ->
                            val active = quickPriority == prio
                            val dotColor = Color(prio.colorHex)
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable {
                                        haptics.tick()
                                        quickPriority = prio
                                    },
                                shape = RoundedCornerShape(50),
                                color = if (active) dotColor.copy(alpha = 0.18f) else colors.pillBg,
                                border = BorderStroke(1.dp, if (active) dotColor else colors.cardBorder)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.5.dp)
                                            .clip(CircleShape)
                                            .background(dotColor)
                                    )
                                    Text(
                                        text = strings.priorityLabel(prio),
                                        color = if (active) dotColor else colors.textSecondary,
                                        fontSize = 11.sp,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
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

        item(key = "tasks_header_filters") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.tasksTitle,
                            color = colors.textPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.3).sp
                        )
                        Text(
                            text = strings.tasksSummaryFmt.format(pendingCount, state.tasks.size),
                            color = colors.textSecondary,
                            fontSize = 12.sp
                        )
                    }
                    GradientPillButton(
                        onClick = {
                            editingTask = null
                            taskModalOpen = true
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
                            text = strings.tasksNewTask,
                            color = Color.White,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                // Status filter chips: All, Active, Done
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TaskFilter.entries.forEach { filter ->
                        val active = filter == selectedFilter
                        val chipBg by animateColorAsState(
                            targetValue = if (active) colors.accentStart else colors.pillBg,
                            animationSpec = tween(180),
                            label = "taskFilterBg"
                        )
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable {
                                    haptics.tick()
                                    selectedFilter = filter
                                },
                            shape = RoundedCornerShape(50),
                            color = chipBg,
                            border = BorderStroke(
                                1.dp,
                                if (active) colors.accentStart else colors.cardBorder
                            )
                        ) {
                            Text(
                                text = strings.taskFilterLabel(filter),
                                color = if (active) Color.White else colors.textSecondary,
                                fontSize = 12.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                // Optional Subject filter chips
                if (state.subjects.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        SubjectFilterChip(
                            label = strings.tasksAllSubjects,
                            dotColor = null,
                            selected = selectedSubjectFilter == null,
                            onClick = { selectedSubjectFilter = null }
                        )
                        state.subjects.forEach { sub ->
                            SubjectFilterChip(
                                label = sub.name,
                                dotColor = Color(sub.colorHex),
                                selected = selectedSubjectFilter == sub.id,
                                onClick = {
                                    selectedSubjectFilter = if (selectedSubjectFilter == sub.id) null else sub.id
                                }
                            )
                        }
                    }
                }
            }
        }

        // 3. Task Cards or Clean Empty State
        if (filteredTasks.isEmpty()) {
            item(key = "tasks_empty_state") {
                MinimalEmptyStateArt(
                    kind = EmptyStateKind.TASKS,
                    title = strings.emptyTasksTitle,
                    subtitle = strings.tasksEmptyBody,
                    actionLabel = strings.emptyTasksAction,
                    onAction = {
                        editingTask = null
                        taskModalOpen = true
                    }
                )
            }
        } else {
            items(
                items = filteredTasks,
                key = { it.id }
            ) { task ->
                val isPinned = pinnedIds.contains(task.id)
                val currentTask by rememberUpdatedState(task)
                val currentOnFocusTask by rememberUpdatedState(onFocusTask)
                val currentOnToggleTaskCompleted by rememberUpdatedState(onToggleTaskCompleted)
                val currentOnShowToast by rememberUpdatedState(onShowToast)
                val dismissState = rememberSwipeToDismissBoxState(
                    confirmValueChange = { value ->
                        value == SwipeToDismissBoxValue.StartToEnd ||
                            value == SwipeToDismissBoxValue.EndToStart
                    },
                    positionalThreshold = { totalDistance -> totalDistance * 0.25f }
                )
                LaunchedEffect(dismissState.currentValue) {
                    when (dismissState.currentValue) {
                        SwipeToDismissBoxValue.StartToEnd -> {
                            haptics.confirm()
                            currentOnFocusTask(currentTask)
                            currentOnShowToast(strings.tasksSwipeStartFocus)
                            dismissState.snapTo(SwipeToDismissBoxValue.Settled)
                        }
                        SwipeToDismissBoxValue.EndToStart -> {
                            val wasCompleted = currentTask.completed
                            val xp = currentOnToggleTaskCompleted(currentTask.id)
                            if (!wasCompleted) {
                                haptics.reward()
                                currentOnShowToast(
                                    if (xp > 0) "${strings.tasksCompleted}! +$xp XP" else strings.tasksSwipeDone
                                )
                            } else {
                                haptics.tick()
                                currentOnShowToast(strings.tasksUndo)
                            }
                            delay(120L)
                            dismissState.snapTo(SwipeToDismissBoxValue.Settled)
                        }
                        SwipeToDismissBoxValue.Settled -> Unit
                    }
                }
                SwipeToDismissBox(
                    state = dismissState,
                    enableDismissFromStartToEnd = true,
                    enableDismissFromEndToStart = true,
                    backgroundContent = {
                        val isStart = dismissState.dismissDirection == SwipeToDismissBoxValue.StartToEnd
                        val bg = if (isStart) colors.accentStart.copy(alpha = 0.9f) else Color(0xFF10B981).copy(alpha = 0.9f)
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(18.dp))
                                .background(bg)
                                .padding(horizontal = 18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = if (isStart) Arrangement.Start else Arrangement.End
                        ) {
                            if (!isStart) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier
                                        .size(18.dp)
                                        .padding(end = 4.dp)
                                )
                            }
                            Text(
                                text = when {
                                    isStart -> strings.tasksSwipeStartFocus
                                    task.completed -> strings.tasksUndo
                                    else -> strings.tasksSwipeDone
                                },
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                        }
                    },
                    content = {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(modifier = Modifier.weight(1f)) {
                                TaskCardItem(
                                    task = task,
                                    subject = task.subjectId?.let { subjectLookup[it] },
                                    onToggleDone = {
                                        val xp = onToggleTaskCompleted(task.id)
                                        if (xp > 0) {
                                            haptics.reward()
                                            onShowToast("${strings.tasksCompleted}! +$xp XP")
                                        }
                                    },
                                    onEdit = {
                                        editingTask = task
                                        taskModalOpen = true
                                    },
                                    onDelete = {
                                        haptics.confirm()
                                        recentlyDeletedTask = task
                                        onDeleteTask(task.id)
                                    },
                                    onFocus = {
                                        onFocusTask(task)
                                        onShowToast(strings.commonFocus)
                                    }
                                )
                            }
                            IconButton(
                                onClick = {
                                    val ok = onTogglePinTop3Task(task.id)
                                    if (!ok) {
                                        onShowToast(strings.tasksTop3LimitToast)
                                    } else {
                                        haptics.tick()
                                    }
                                },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = if (isPinned) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                    contentDescription = strings.tasksTop3Title,
                                    tint = if (isPinned) colors.accentStart else colors.textMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                )
            }
        }
    }

    // Inline Undo Delete snackbar above bottom dock
    val deleted = recentlyDeletedTask
    if (deleted != null) {
        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(start = 20.dp, end = 20.dp, bottom = 92.dp),
            shape = RoundedCornerShape(50),
            color = colors.cardSurfaceElevated,
            border = BorderStroke(1.dp, colors.accentStart.copy(alpha = 0.45f)),
            shadowElevation = 6.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = strings.tasksDeletedToast,
                    color = colors.textPrimary,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Text(
                    text = strings.tasksUndo,
                    color = colors.accentStart,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.clickable {
                        haptics.confirm()
                        onRestoreTask(deleted)
                        recentlyDeletedTask = null
                    }
                )
            }
        }
    }
    }

    if (showGoalEditDialog) {
        EditGoalTitleDialog(
            currentTitle = state.dailyGoalTitle,
            onDismiss = { showGoalEditDialog = false },
            onSave = { newTitle ->
                onUpdateGoalTitle(newTitle)
                showGoalEditDialog = false
                onShowToast(strings.commonSave)
            }
        )
    }

    if (taskModalOpen) {
        TaskEditorDialog(
            existingTask = editingTask,
            subjects = state.subjects,
            onAddSubject = onAddSubject,
            onDismiss = { taskModalOpen = false },
            onSave = { title, subjectId, priority, durationMinutes, dueDateKey, estimatedPomodoros, isHalfTime, subTasks, notes ->
                val fullSaver = onSaveTaskFull
                if (fullSaver != null) {
                    fullSaver(
                        editingTask?.id,
                        title,
                        subjectId,
                        priority,
                        durationMinutes,
                        dueDateKey,
                        estimatedPomodoros,
                        isHalfTime,
                        subTasks,
                        notes
                    )
                } else {
                    onSaveTask(editingTask?.id, title, subjectId, priority, durationMinutes, dueDateKey)
                }
                taskModalOpen = false
                onShowToast(strings.commonSave)
            }
        )
    }
}

@Composable
private fun DailyStudyGoalCard(
    goalTitle: String,
    todayMinutes: Int,
    dailyGoalMinutes: Int,
    dailyGoalPercent: Int,
    onEditTitle: () -> Unit,
    onLogQuick15: () -> Unit
) {
    val colors = StudyFlowTheme.colors
    val strings = LocalAppStrings.current
    val targetFrac = (dailyGoalPercent / 100f).coerceIn(0f, 1f)
    val animatedFrac by animateFloatAsState(
        targetValue = targetFrac,
        animationSpec = tween(durationMillis = 560, easing = FastOutSlowInEasing),
        label = "goalBarProgress"
    )
    val formattedToday = remember(todayMinutes) { StudyFlowUiState.formatMinutesCompact(todayMinutes) }
    val formattedGoal = remember(dailyGoalMinutes) { StudyFlowUiState.formatMinutesCompact(dailyGoalMinutes) }

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        elevated = true
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = goalTitle,
                    color = colors.textPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.pillBg)
                        .clickable { onEditTitle() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = strings.tasksRenameGoalTitle,
                        tint = colors.textSecondary,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = colors.pillActiveBg,
                border = BorderStroke(1.dp, colors.accentStart.copy(alpha = 0.35f))
            ) {
                Text(
                    text = "$dailyGoalPercent%",
                    color = colors.accentStart,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = formattedToday,
                    color = colors.textPrimary,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.5).sp
                )
                Text(
                    text = "/ $formattedGoal",
                    color = colors.textSecondary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(bottom = 3.dp)
                )
            }
            GradientPillButton(
                onClick = onLogQuick15,
                horizontalPadding = 13.dp,
                verticalPadding = 8.dp
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = strings.tasksLog15,
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(9.dp)
                .clip(RoundedCornerShape(50))
                .background(colors.pillBg)
        ) {
            if (animatedFrac > 0.005f) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(animatedFrac.coerceAtLeast(0.03f))
                        .clip(RoundedCornerShape(50))
                        .background(
                            Brush.horizontalGradient(
                                colors = if (dailyGoalPercent >= 100) {
                                    listOf(colors.success, Color(0xFF38BDF8))
                                } else {
                                    listOf(colors.accentStart, colors.accentEnd)
                                }
                            )
                        )
                )
            }
        }
    }
}

@Composable
private fun SubjectFilterChip(
    label: String,
    dotColor: Color?,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = StudyFlowTheme.colors
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable { onClick() },
        shape = RoundedCornerShape(50),
        color = if (selected) colors.pillActiveBg else colors.cardSurface,
        border = BorderStroke(
            1.dp,
            if (selected) colors.accentStart.copy(alpha = 0.55f) else colors.cardBorder
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (dotColor != null) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
            }
            Text(
                text = label,
                color = if (selected) colors.accentStart else colors.textSecondary,
                fontSize = 11.5.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun TaskCardItem(
    task: FocusTaskOption,
    subject: StudySubject?,
    onToggleDone: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onFocus: () -> Unit
) {
    val colors = StudyFlowTheme.colors
    val strings = LocalAppStrings.current
    val haptics = LocalHapticsHelper.current
    var menuExpanded by remember { mutableStateOf(false) }

    val checkScale by animateFloatAsState(
        targetValue = if (task.completed) 1f else 0.92f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "taskCheckScale"
    )
    val checkBg by animateColorAsState(
        targetValue = if (task.completed) colors.success else Color.Transparent,
        animationSpec = tween(180),
        label = "taskCheckBg"
    )
    val priorityColor = Color(task.priority.colorHex)
    val dueDisplay = remember(task.dueDateKey) { formatDueDateShort(task.dueDateKey) }

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (task.completed) 0.72f else 1f),
        shape = RoundedCornerShape(18.dp),
        contentPadding = PaddingValues(horizontal = 13.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Animated circular checkbox
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .graphicsLayer {
                        scaleX = checkScale
                        scaleY = checkScale
                    }
                    .clip(CircleShape)
                    .background(checkBg)
                    .border(
                        width = 1.6.dp,
                        color = if (task.completed) colors.success else colors.textSecondary.copy(alpha = 0.55f),
                        shape = CircleShape
                    )
                    .clickable {
                        haptics.tick()
                        onToggleDone()
                    },
                contentAlignment = Alignment.Center
            ) {
                if (task.completed) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = strings.tasksCompleted,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            // Title + meta badges
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = task.title,
                    color = colors.textPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (subject != null) {
                        val subColor = Color(subject.colorHex)
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = subColor.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, subColor.copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(subColor)
                                )
                                Text(
                                    text = subject.name,
                                    color = subColor,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    // Priority pill
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = priorityColor.copy(alpha = 0.14f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Flag,
                                contentDescription = null,
                                tint = priorityColor,
                                modifier = Modifier.size(10.dp)
                            )
                            Text(
                                text = strings.priorityLabel(task.priority),
                                color = priorityColor,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    // Duration pill (+ 0.5x badge if Half-Time)
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = colors.pillBg
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = colors.textSecondary,
                                modifier = Modifier.size(10.dp)
                            )
                            Text(
                                text = if (task.isHalfTime) "${task.durationMinutes}${strings.commonMinShort} · 0.5x" else "${task.durationMinutes}${strings.commonMinShort}",
                                color = colors.textSecondary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    // Pomodoro dots pill
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0xFFFB7185).copy(alpha = 0.10f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            PomodoroDotsRow(
                                completed = task.completedPomodoros,
                                estimated = task.estimatedPomodoros,
                                filledColor = Color(0xFFFB7185),
                                emptyStrokeColor = colors.textMuted.copy(alpha = 0.55f),
                                dotSize = 8.5.dp,
                                maxVisibleIcons = 4
                            )
                            Text(
                                text = "${task.completedPomodoros}/${task.estimatedPomodoros}",
                                color = Color(0xFFFB7185),
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    // Sub-tasks progress badge
                    if (task.subTasks.isNotEmpty()) {
                        val doneSubs = task.subTasks.count { it.completed }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = colors.pillBg
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.TaskAlt,
                                    contentDescription = null,
                                    tint = if (doneSubs == task.subTasks.size) colors.success else colors.textSecondary,
                                    modifier = Modifier.size(10.dp)
                                )
                                Text(
                                    text = "$doneSubs/${task.subTasks.size}",
                                    color = if (doneSubs == task.subTasks.size) colors.success else colors.textSecondary,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    if (!dueDisplay.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = colors.pillBg
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CalendarToday,
                                    contentDescription = null,
                                    tint = colors.textSecondary,
                                    modifier = Modifier.size(9.dp)
                                )
                                Text(
                                    text = dueDisplay,
                                    color = colors.textSecondary,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }

            // Focus Play button + overflow menu
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable {
                            haptics.tick()
                            onFocus()
                        },
                    shape = RoundedCornerShape(50),
                    color = colors.pillActiveBg,
                    border = BorderStroke(1.dp, colors.accentStart.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = strings.commonFocus,
                            tint = colors.accentStart,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = strings.commonFocus,
                            color = colors.accentStart,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                Box {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .clickable { menuExpanded = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = strings.tasksOptions,
                            tint = colors.textSecondary,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        containerColor = colors.cardSurfaceElevated
                    ) {
                        DropdownMenuItem(
                            text = { Text(strings.commonEdit, color = colors.textPrimary, fontSize = 13.sp) },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.Edit,
                                    contentDescription = null,
                                    tint = colors.textSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onEdit()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(strings.commonDelete, color = colors.danger, fontSize = 13.sp) },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.Delete,
                                    contentDescription = null,
                                    tint = colors.danger,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onDelete()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EditGoalTitleDialog(
    currentTitle: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    val colors = StudyFlowTheme.colors
    val strings = LocalAppStrings.current
    var draft by remember(currentTitle) { mutableStateOf(currentTitle) }

    Dialog(onDismissRequest = onDismiss) {
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 340.dp),
            shape = RoundedCornerShape(24.dp),
            elevated = true
        ) {
            Text(
                text = strings.tasksRenameGoalTitle,
                color = colors.textPrimary,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = draft,
                onValueChange = { if (it.length <= 40) draft = it },
                placeholder = { Text(strings.tasksRenameGoalHint, color = colors.textSecondary) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = studyFlowTextFieldColors()
            )
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(50))
                        .clickable { onDismiss() },
                    shape = RoundedCornerShape(50),
                    color = colors.pillBg,
                    border = BorderStroke(1.dp, colors.cardBorder)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(strings.commonCancel, color = colors.textSecondary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                GradientPillButton(
                    onClick = { onSave(draft) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(strings.commonSave, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun TaskEditorDialog(
    existingTask: FocusTaskOption?,
    subjects: List<StudySubject>,
    onAddSubject: (String, Long) -> Unit,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        subjectId: String?,
        priority: TaskPriority,
        durationMinutes: Int,
        dueDateKey: String?,
        estimatedPomodoros: Int,
        isHalfTime: Boolean,
        subTasks: List<SubTaskItem>,
        notes: String
    ) -> Unit
) {
    val colors = StudyFlowTheme.colors
    val strings = LocalAppStrings.current
    val context = LocalContext.current

    var title by remember(existingTask) { mutableStateOf(existingTask?.title.orEmpty()) }
    var selectedSubjectId by remember(existingTask) { mutableStateOf(existingTask?.subjectId) }
    var priority by remember(existingTask) { mutableStateOf(existingTask?.priority ?: TaskPriority.MEDIUM) }
    var durationMinutes by remember(existingTask) { mutableIntStateOf(existingTask?.durationMinutes ?: 25) }
    var customDurationText by remember(existingTask) { mutableStateOf((existingTask?.durationMinutes ?: 25).toString()) }
    var dueDateKey by remember(existingTask) { mutableStateOf(existingTask?.dueDateKey) }
    var estimatedPomodoros by remember(existingTask) { mutableIntStateOf((existingTask?.estimatedPomodoros ?: 1).coerceIn(1, 12)) }
    var isHalfTime by remember(existingTask) { mutableStateOf(existingTask?.isHalfTime ?: false) }
    var subTasks by remember(existingTask) { mutableStateOf(existingTask?.subTasks ?: emptyList()) }
    var newSubTaskText by remember(existingTask) { mutableStateOf("") }
    var notes by remember(existingTask) { mutableStateOf(existingTask?.notes.orEmpty()) }

    var showInlineSubject by remember { mutableStateOf(false) }
    var newSubName by remember { mutableStateOf("") }
    var newSubColor by remember { mutableLongStateOf(StudyFlowUiState.SUBJECT_PALETTE[0]) }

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
                        text = if (existingTask == null) strings.tasksNewTask else strings.tasksEditTaskTitle,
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
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = strings.commonClose,
                            tint = colors.textSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                // Task Title
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 60) title = it },
                    label = { Text(strings.tasksNewTask) },
                    placeholder = { Text(strings.timerTaskTitlePlaceholder) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = studyFlowTextFieldColors()
                )

                // Subject Selector + Inline "+ New"
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(strings.tasksSubjectLabel, color = colors.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = if (showInlineSubject) strings.commonClose else "+ ${strings.timerNewSubject}",
                            color = colors.accentStart,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.clickable { showInlineSubject = !showInlineSubject }
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SubjectFilterChip(
                            label = strings.commonNone,
                            dotColor = null,
                            selected = selectedSubjectId == null,
                            onClick = { selectedSubjectId = null }
                        )
                        subjects.forEach { sub ->
                            SubjectFilterChip(
                                label = sub.name,
                                dotColor = Color(sub.colorHex),
                                selected = selectedSubjectId == sub.id,
                                onClick = { selectedSubjectId = sub.id }
                            )
                        }
                    }
                    if (showInlineSubject) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(colors.pillBg)
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = newSubName,
                                onValueChange = { if (it.length <= 24) newSubName = it },
                                placeholder = { Text(strings.timerSubjectPlaceholder, fontSize = 12.sp) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                colors = studyFlowTextFieldColors()
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    StudyFlowUiState.SUBJECT_PALETTE.take(6).forEach { hex ->
                                        val isPicked = hex == newSubColor
                                        Box(
                                            modifier = Modifier
                                                .size(22.dp)
                                                .clip(CircleShape)
                                                .background(Color(hex))
                                                .border(
                                                    width = if (isPicked) 2.dp else 0.dp,
                                                    color = if (isPicked) Color.White else Color.Transparent,
                                                    shape = CircleShape
                                                )
                                                .clickable { newSubColor = hex }
                                        )
                                    }
                                }
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .clickable {
                                            if (newSubName.isNotBlank()) {
                                                onAddSubject(newSubName.trim(), newSubColor)
                                                newSubName = ""
                                                showInlineSubject = false
                                            }
                                        },
                                    shape = RoundedCornerShape(50),
                                    color = colors.accentStart
                                ) {
                                    Text(
                                        text = strings.commonAdd,
                                        color = Color.White,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Priority chips
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(strings.tasksPriorityLabel, color = colors.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TaskPriority.entries.forEach { p ->
                            val selected = p == priority
                            val pColor = Color(p.colorHex)
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(50))
                                    .clickable { priority = p },
                                shape = RoundedCornerShape(50),
                                color = if (selected) pColor.copy(alpha = 0.22f) else colors.pillBg,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) pColor else colors.cardBorder
                                )
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = strings.priorityLabel(p),
                                        color = if (selected) pColor else colors.textSecondary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }

                // Estimated Minutes
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(strings.tasksDurationLabel, color = colors.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(25, 45, 60, 90).forEach { preset ->
                            val selected = durationMinutes == preset
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(50))
                                    .clickable {
                                        durationMinutes = preset
                                        customDurationText = preset.toString()
                                    },
                                shape = RoundedCornerShape(50),
                                color = if (selected) colors.pillActiveBg else colors.pillBg,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) colors.accentStart else colors.cardBorder
                                )
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 7.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "$preset${strings.commonMinShort}",
                                        color = if (selected) colors.accentStart else colors.textSecondary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                    OutlinedTextField(
                        value = customDurationText,
                        onValueChange = { raw ->
                            val digits = raw.filter { it.isDigit() }.take(3)
                            customDurationText = digits
                            digits.toIntOrNull()?.let { durationMinutes = it.coerceIn(5, 180) }
                        },
                        label = { Text("${strings.tasksDurationLabel} (5–180)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = studyFlowTextFieldColors()
                    )
                }

                // Optional Due Date Picker
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(strings.tasksDueLabel, color = colors.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    val cal = Calendar.getInstance()
                                    dueDateKey?.let { key ->
                                        try {
                                            SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(key)?.let { cal.time = it }
                                        } catch (_: Exception) {
                                        }
                                    }
                                    DatePickerDialog(
                                        context,
                                        { _, year, month, dayOfMonth ->
                                            val picked = Calendar.getInstance().apply {
                                                set(year, month, dayOfMonth, 12, 0, 0)
                                            }
                                            dueDateKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(picked.time)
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
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CalendarToday,
                                    contentDescription = null,
                                    tint = colors.accentStart,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = formatDueDateShort(dueDateKey) ?: strings.tasksDueLabel,
                                    color = if (dueDateKey != null) colors.textPrimary else colors.textSecondary,
                                    fontSize = 13.sp
                                )
                            }
                        }
                        if (dueDateKey != null) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.pillBg)
                                    .clickable { dueDateKey = null },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = strings.tasksClearDate,
                                    tint = colors.textSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                // Estimated Pomodoro Count (1..12 via -/+ or quick chips 1, 2, 4, 6) + 0.5x Half-Time toggle
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Estimated Pomodoros",
                            color = colors.textSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        PomodoroDotsRow(
                            completed = existingTask?.completedPomodoros ?: 0,
                            estimated = estimatedPomodoros,
                            filledColor = Color(0xFFFB7185),
                            emptyStrokeColor = colors.textMuted.copy(alpha = 0.55f),
                            dotSize = 10.dp,
                            maxVisibleIcons = 6
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // - button
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(colors.pillBg)
                                .border(1.dp, colors.cardBorder, CircleShape)
                                .clickable { if (estimatedPomodoros > 1) estimatedPomodoros -= 1 },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Remove,
                                contentDescription = "Decrease pomodoros",
                                tint = colors.textPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            text = estimatedPomodoros.toString(),
                            color = colors.textPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.width(26.dp)
                        )
                        // + button
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(colors.pillBg)
                                .border(1.dp, colors.cardBorder, CircleShape)
                                .clickable { if (estimatedPomodoros < 12) estimatedPomodoros += 1 },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Increase pomodoros",
                                tint = colors.textPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        listOf(1, 2, 4, 6).forEach { count ->
                            val selected = estimatedPomodoros == count
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(50))
                                    .clickable { estimatedPomodoros = count },
                                shape = RoundedCornerShape(50),
                                color = if (selected) Color(0xFFFB7185).copy(alpha = 0.18f) else colors.pillBg,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) Color(0xFFFB7185) else colors.cardBorder
                                )
                            ) {
                                Text(
                                    text = "$count",
                                    color = if (selected) Color(0xFFFB7185) else colors.textSecondary,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 7.dp)
                                )
                            }
                        }
                    }
                    // 0.5x Half-Time quick option chip
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (isHalfTime) colors.accentStart.copy(alpha = 0.16f) else colors.pillBg,
                        border = BorderStroke(
                            1.dp,
                            if (isHalfTime) colors.accentStart else colors.cardBorder
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable {
                                val nextHalf = !isHalfTime
                                isHalfTime = nextHalf
                                if (nextHalf && durationMinutes >= 20) {
                                    durationMinutes = (durationMinutes / 2).coerceIn(5, 90)
                                    customDurationText = durationMinutes.toString()
                                } else if (!nextHalf && durationMinutes <= 15) {
                                    durationMinutes = (durationMinutes * 2).coerceIn(10, 180)
                                    customDurationText = durationMinutes.toString()
                                }
                            }
                    ) {
                        Text(
                            text = if (isHalfTime) "0.5x Half-Time ON (${durationMinutes}m)" else "0.5x Half-Time Pomodoro",
                            color = if (isHalfTime) colors.accentStart else colors.textSecondary,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }

                // Sub-tasks & Checklist CRUD
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Sub-tasks (${subTasks.count { it.completed }}/${subTasks.size})",
                        color = colors.textSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    subTasks.forEach { sub ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.pillBg)
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(if (sub.completed) colors.success else Color.Transparent)
                                    .border(
                                        1.5.dp,
                                        if (sub.completed) colors.success else colors.textSecondary.copy(alpha = 0.55f),
                                        CircleShape
                                    )
                                    .clickable {
                                        subTasks = subTasks.map { item ->
                                            if (item.id == sub.id) item.copy(completed = !item.completed) else item
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (sub.completed) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                            Text(
                                text = sub.title,
                                color = if (sub.completed) colors.textSecondary else colors.textPrimary,
                                fontSize = 12.5.sp,
                                textDecoration = if (sub.completed) TextDecoration.LineThrough else TextDecoration.None,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Delete sub-task",
                                tint = colors.textSecondary,
                                modifier = Modifier
                                    .size(16.dp)
                                    .clickable {
                                        subTasks = subTasks.filterNot { it.id == sub.id }
                                    }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = newSubTaskText,
                            onValueChange = { if (it.length <= 120) newSubTaskText = it },
                            placeholder = { Text("Add checklist item...", fontSize = 12.sp) },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            colors = studyFlowTextFieldColors()
                        )
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.accentStart)
                                .clickable {
                                    val clean = newSubTaskText.trim()
                                    if (clean.isNotEmpty()) {
                                        val newItem = SubTaskItem(
                                            id = "sub_${System.currentTimeMillis()}_${subTasks.size}",
                                            title = clean,
                                            completed = false
                                        )
                                        subTasks = subTasks + newItem
                                        newSubTaskText = ""
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Add sub-task",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // Multi-line Notes field
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Notes",
                        color = colors.textSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { if (it.length <= 2000) notes = it },
                        placeholder = { Text("Key formulas, chapters, or links...", fontSize = 12.sp) },
                        minLines = 3,
                        maxLines = 6,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = studyFlowTextFieldColors()
                    )
                }

                // Actions
                Spacer(modifier = Modifier.height(4.dp))
                GradientPillButton(
                    enabled = title.isNotBlank(),
                    onClick = {
                        onSave(
                            title.trim(),
                            selectedSubjectId,
                            priority,
                            durationMinutes.coerceIn(5, 180),
                            dueDateKey,
                            estimatedPomodoros.coerceIn(1, 12),
                            isHalfTime,
                            subTasks,
                            notes.take(2000)
                        )
                    },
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
private fun studyFlowTextFieldColors() = OutlinedTextFieldDefaults.colors(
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

private fun formatDueDateShort(dayKey: String?): String? {
    if (dayKey.isNullOrBlank()) return null
    return try {
        val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(dayKey) ?: return null
        SimpleDateFormat("MMM d", Locale.US).format(parsed)
    } catch (_: Exception) {
        null
    }
}
