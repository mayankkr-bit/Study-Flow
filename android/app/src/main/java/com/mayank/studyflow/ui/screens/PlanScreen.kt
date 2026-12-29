package com.mayank.studyflow.ui.screens

import android.app.DatePickerDialog
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.graphicsLayer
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.mayank.studyflow.data.XpCalculator
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.mayank.studyflow.data.PlannerTarget
import com.mayank.studyflow.data.StudyBlock
import com.mayank.studyflow.data.StudyFlowUiState
import com.mayank.studyflow.data.SubjectDifficulty
import com.mayank.studyflow.ui.components.EmptyStateKind
import com.mayank.studyflow.ui.components.MinimalEmptyStateArt
import com.mayank.studyflow.ui.components.StudyFlowIntelligenceChip
import com.mayank.studyflow.ui.theme.GlassCard
import com.mayank.studyflow.ui.theme.GradientPillButton
import com.mayank.studyflow.ui.theme.LocalAnimationsActive
import com.mayank.studyflow.ui.theme.LocalAppStrings
import com.mayank.studyflow.ui.theme.LocalHapticsHelper
import com.mayank.studyflow.ui.theme.StudyFlowTheme
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Pure Kotlin + Jetpack Compose Adaptive Study Planner screen.
 * Replaces all placeholder cards with daily study limit slider, rest days chips,
 * subject & exam target CRUD, and auto-generated balanced daily study blocks.
 */
@Composable
fun PlanScreen(
    state: StudyFlowUiState,
    onSetDailyHours: (Float, Boolean) -> Unit,
    onToggleRestDay: (Int) -> Unit,
    onSaveTarget: (existingId: String?, name: String, colorHex: Long, examDateKey: String, difficulty: SubjectDifficulty, totalHoursNeeded: Float, hoursCompleted: Float) -> Unit,
    onDeleteTarget: (String) -> Unit,
    onStartStudyBlock: (StudyBlock) -> Unit,
    onConvertBlockToTask: (StudyBlock) -> Unit,
    onApplySmartSchedule: (Int, List<StudyBlock>) -> Unit = { _, _ -> },
    onShowToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = StudyFlowTheme.colors
    val strings = LocalAppStrings.current
    val haptics = LocalHapticsHelper.current
    val planner = state.planner

    var targetModalOpen by remember { mutableStateOf(false) }
    var editingTarget by remember { mutableStateOf<PlannerTarget?>(null) }

    val groupedBlocks = remember(planner.generatedBlocks) {
        planner.generatedBlocks.groupBy { it.dayLabel }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 128.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Screen Header
        item(key = "plan_title") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp, vertical = 2.dp)
            ) {
                Text(
                    text = strings.planTitle,
                    color = colors.textPrimary,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.4).sp
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = strings.planSubtitle,
                    color = colors.textSecondary,
                    fontSize = 12.sp
                )
            }
        }

        // 0. Compact StudyFlow Intelligence Quick-Glance Chip
        item(key = "intelligence_quick_chip") {
            StudyFlowIntelligenceChip(
                state = state,
                onQuickBuildPlan = { hrs, blocks ->
                    onApplySmartSchedule(hrs, blocks)
                    onShowToast("Built ${blocks.size} smart blocks for today (${hrs}h)")
                }
            )
        }

        // 1. Adaptive Study Planner Settings Card
        item(key = "planner_settings_card") {
            PlannerSettingsCard(
                dailyHoursLimit = planner.dailyHoursLimit,
                restDays = planner.restDays,
                onDailyHoursChange = onSetDailyHours,
                onToggleRestDay = onToggleRestDay
            )
        }

        // 2. Subjects & Exam Targets Header
        item(key = "targets_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.planSubjectsExams,
                        color = colors.textPrimary,
                        fontSize = 16.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${planner.targets.size}",
                        color = colors.textSecondary,
                        fontSize = 11.5.sp
                    )
                }
                GradientPillButton(
                    onClick = {
                        editingTarget = null
                        targetModalOpen = true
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
                        text = strings.planAddEntry,
                        color = Color.White,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        // Subject Target Cards or Empty State
        if (planner.targets.isEmpty()) {
            item(key = "targets_empty") {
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
                            text = strings.planNoTargetsTitle,
                            color = colors.textPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = strings.planNoTargetsBody,
                            color = colors.textSecondary,
                            fontSize = 12.5.sp,
                            lineHeight = 18.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 10.dp)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        GradientPillButton(
                            onClick = {
                                editingTarget = null
                                targetModalOpen = true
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
                                text = strings.planAddEntry,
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
                items = planner.targets,
                key = { it.id }
            ) { target ->
                PlannerTargetCard(
                    target = target,
                    onEdit = {
                        editingTarget = target
                        targetModalOpen = true
                    },
                    onDelete = {
                        onDeleteTarget(target.id)
                        onShowToast(strings.commonDelete)
                    }
                )
            }
        }

        // 3. Auto-Generated Daily Study Blocks
        item(key = "blocks_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, start = 2.dp, end = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = colors.accentStart,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = strings.planTodayBlocks,
                    color = colors.textPrimary,
                    fontSize = 16.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        if (groupedBlocks.isEmpty()) {
            item(key = "blocks_empty") {
                MinimalEmptyStateArt(
                    kind = EmptyStateKind.PLAN,
                    title = strings.emptyPlanTitle,
                    subtitle = strings.planNoTargetsBody,
                    actionLabel = strings.emptyPlanAction,
                    onAction = {
                        editingTarget = null
                        targetModalOpen = true
                    }
                )
            }
        } else {
            // Live crimson "NOW" timeline indicator with pulsing dot & 1-tap Start Block chip
            val activeNowBlock = groupedBlocks.values.firstOrNull()?.firstOrNull()
            if (activeNowBlock != null) {
                item(key = "plan_live_now_marker") {
                    val calNow = Calendar.getInstance()
                    val nowText = "%02d:%02d".format(calNow.get(Calendar.HOUR_OF_DAY), calNow.get(Calendar.MINUTE))
                    val dotScale = if (LocalAnimationsActive.current) {
                        val pulse = androidx.compose.animation.core.rememberInfiniteTransition(label = "planNowPulse")
                        pulse.animateFloat(
                            initialValue = 0.85f,
                            targetValue = 1.25f,
                            animationSpec = androidx.compose.animation.core.infiniteRepeatable(
                                animation = androidx.compose.animation.core.tween(950),
                                repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
                            ),
                            label = "nowDotScale"
                        ).value
                    } else {
                        1f
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .graphicsLayer {
                                    scaleX = dotScale
                                    scaleY = dotScale
                                }
                                .clip(CircleShape)
                                .background(colors.accentStart)
                        )
                        Text(
                            text = "${strings.planNowLabel} · $nowText",
                            color = colors.accentStart,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(2.dp)
                                .background(colors.accentStart.copy(alpha = 0.6f))
                        )
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = colors.accentStart,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    haptics.confirm()
                                    onStartStudyBlock(activeNowBlock)
                                }
                        ) {
                            Text(
                                text = strings.planStartBlockBtn,
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
            groupedBlocks.forEach { (dayLabel, dayBlocks) ->
                item(key = "day_hdr_$dayLabel") {
                    val dayTotalMin = dayBlocks.sumOf { it.recommendedMinutes }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = dayLabel,
                            color = colors.textPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = strings.planPlannedFmt.format(StudyFlowUiState.formatMinutesCompact(dayTotalMin)),
                            color = colors.textSecondary,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                items(
                    items = dayBlocks,
                    key = { it.id }
                ) { block ->
                    StudyBlockCard(
                        block = block,
                        onStart = {
                            onStartStudyBlock(block)
                            onShowToast("${block.subjectName} (${block.recommendedMinutes}${strings.commonMinShort})")
                        },
                        onConvertToTask = {
                            onConvertBlockToTask(block)
                            onShowToast(strings.tasksNewTask)
                        }
                    )
                }
            }
        }
    }

    if (targetModalOpen) {
        PlannerTargetEditorDialog(
            existingTarget = editingTarget,
            onDismiss = { targetModalOpen = false },
            onSave = { name, colorHex, examDateKey, difficulty, totalHours, doneHours ->
                onSaveTarget(editingTarget?.id, name, colorHex, examDateKey, difficulty, totalHours, doneHours)
                targetModalOpen = false
                onShowToast(strings.commonSave)
            }
        )
    }
}

@Composable
private fun PlannerSettingsCard(
    dailyHoursLimit: Float,
    restDays: Set<Int>,
    onDailyHoursChange: (Float, Boolean) -> Unit,
    onToggleRestDay: (Int) -> Unit
) {
    val colors = StudyFlowTheme.colors
    val strings = LocalAppStrings.current
    val haptics = LocalHapticsHelper.current
    val maxHours = XpCalculator.MAX_DAILY_GOAL_HOURS.toFloat()
    var sliderValue by remember(dailyHoursLimit) { mutableFloatStateOf(dailyHoursLimit.coerceIn(1f, maxHours)) }
    var lastHapticStep by remember(dailyHoursLimit) { mutableIntStateOf((sliderValue * 2f).roundToInt()) }
    var hasUnpersistedDrag by remember(dailyHoursLimit) { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose {
            if (hasUnpersistedDrag) {
                val snapped = ((sliderValue * 2f).roundToInt() / 2f).coerceIn(1f, maxHours)
                onDailyHoursChange(snapped, true)
            }
        }
    }

    val formattedHours = remember(sliderValue, strings) {
        val snapped = (sliderValue * 2f).roundToInt() / 2f
        val num = if (snapped % 1f == 0f) "${snapped.toInt()}" else "$snapped"
        "$num${strings.commonHourShort}"
    }
    val dayLabels = strings.calWeekdaysSingle
    val activeDaysCount = (7 - restDays.size).coerceAtLeast(1)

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
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = null,
                        tint = colors.accentStart,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = strings.planDailyLimit,
                    color = colors.textPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(colors.pillBg)
                        .border(1.dp, colors.cardBorder, CircleShape)
                        .clickable {
                            val next = ((sliderValue - 0.5f) * 2f).roundToInt() / 2f
                            val clamped = next.coerceIn(1f, maxHours)
                            if (clamped != sliderValue) {
                                haptics.tick()
                                sliderValue = clamped
                                lastHapticStep = (clamped * 2f).roundToInt()
                                hasUnpersistedDrag = false
                                onDailyHoursChange(clamped, true)
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Remove,
                        contentDescription = null,
                        tint = colors.textPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = colors.pillActiveBg,
                    border = BorderStroke(1.dp, colors.accentStart.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = formattedHours,
                        color = colors.accentStart,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(colors.pillBg)
                        .border(1.dp, colors.cardBorder, CircleShape)
                        .clickable {
                            val next = ((sliderValue + 0.5f) * 2f).roundToInt() / 2f
                            val clamped = next.coerceIn(1f, maxHours)
                            if (clamped != sliderValue) {
                                haptics.tick()
                                sliderValue = clamped
                                lastHapticStep = (clamped * 2f).roundToInt()
                                hasUnpersistedDrag = false
                                onDailyHoursChange(clamped, true)
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = colors.textPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Slider(
            value = sliderValue,
            onValueChange = { raw ->
                sliderValue = raw
                hasUnpersistedDrag = true
                val step = (raw * 2f).roundToInt()
                if (step != lastHapticStep) {
                    lastHapticStep = step
                    haptics.tick()
                    onDailyHoursChange(step / 2f, false)
                }
            },
            onValueChangeFinished = {
                val snapped = ((sliderValue * 2f).roundToInt() / 2f).coerceIn(1f, maxHours)
                hasUnpersistedDrag = false
                onDailyHoursChange(snapped, true)
            },
            valueRange = 1f..maxHours,
            steps = 37,
            colors = SliderDefaults.colors(
                thumbColor = colors.accentStart,
                activeTrackColor = colors.accentStart,
                inactiveTrackColor = colors.pillBg,
                activeTickColor = Color.Transparent,
                inactiveTickColor = Color.Transparent
            )
        )

        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = strings.planRestDays,
                color = colors.textSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = strings.planActiveDaysFmt.format(activeDaysCount),
                color = colors.textSecondary,
                fontSize = 11.sp,
                maxLines = 1,
                softWrap = false
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            dayLabels.forEachIndexed { idx, label ->
                val isRest = restDays.contains(idx)
                val bg by animateColorAsState(
                    targetValue = if (isRest) colors.accentStart else colors.pillBg,
                    animationSpec = tween(160),
                    label = "restDayBg"
                )
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            haptics.tick()
                            onToggleRestDay(idx)
                        },
                    shape = RoundedCornerShape(12.dp),
                    color = bg,
                    border = BorderStroke(
                        1.dp,
                        if (isRest) colors.accentStart else colors.cardBorder
                    )
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            color = if (isRest) Color.White else colors.textSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlannerTargetCard(
    target: PlannerTarget,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = StudyFlowTheme.colors
    val strings = LocalAppStrings.current
    val subColor = Color(target.colorHex)
    val diffColor = Color(target.difficulty.colorHex)
    val animatedProgress by animateFloatAsState(
        targetValue = target.progressFraction,
        animationSpec = tween(520, easing = FastOutSlowInEasing),
        label = "targetProgress"
    )
    val daysLeft = remember(target.examDateKey) { computeDaysUntil(target.examDateKey) }
    val countdownLabel = when {
        daysLeft < 0 -> strings.calPhasePassed
        daysLeft == 0 -> strings.calPhaseToday
        daysLeft == 1 -> strings.calPhaseTomorrow
        else -> "$daysLeft${strings.commonDayShort} ${strings.commonLeft}"
    }
    val countdownColor = when {
        daysLeft <= 3 -> colors.danger
        daysLeft <= 7 -> colors.warning
        else -> colors.success
    }

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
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
                Box(
                    modifier = Modifier
                        .size(11.dp)
                        .clip(CircleShape)
                        .background(subColor)
                )
                Text(
                    text = target.name,
                    color = colors.textPrimary,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = countdownColor.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, countdownColor.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = countdownLabel,
                        color = countdownColor,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .clickable { onEdit() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = strings.planEditTarget,
                        tint = colors.textSecondary,
                        modifier = Modifier.size(15.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .clickable { onDelete() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Delete,
                        contentDescription = strings.planDeleteTarget,
                        tint = colors.danger.copy(alpha = 0.85f),
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = diffColor.copy(alpha = 0.14f)
            ) {
                Text(
                    text = strings.difficultyLabel(target.difficulty),
                    color = diffColor,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
            Text(
                text = "${formatHoursCompact(target.hoursCompleted)} / ${formatHoursCompact(target.totalHoursNeeded)}${strings.commonHourShort}",
                color = colors.textSecondary,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        Spacer(modifier = Modifier.height(7.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(50))
                .background(colors.pillBg)
        ) {
            if (animatedProgress > 0.005f) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(animatedProgress.coerceAtLeast(0.03f))
                        .clip(RoundedCornerShape(50))
                        .background(
                            Brush.horizontalGradient(
                                listOf(subColor, subColor.copy(alpha = 0.72f))
                            )
                        )
                )
            }
        }
    }
}

@Composable
private fun StudyBlockCard(
    block: StudyBlock,
    onStart: () -> Unit,
    onConvertToTask: () -> Unit
) {
    val colors = StudyFlowTheme.colors
    val strings = LocalAppStrings.current
    val subColor = Color(block.colorHex)

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        contentPadding = PaddingValues(0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 0.dp, end = 12.dp, top = 11.dp, bottom = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left subject color indicator bar
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .height(42.dp)
                    .clip(RoundedCornerShape(topEnd = 6.dp, bottomEnd = 6.dp))
                    .background(subColor)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = block.subjectName,
                    color = colors.textPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = colors.textSecondary,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = "${block.recommendedMinutes}${strings.commonMinShort} · ${strings.difficultyLabel(block.difficulty)} · ${block.daysUntilExam}${strings.commonDayShort}",
                        color = colors.textSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable { onConvertToTask() },
                    shape = RoundedCornerShape(50),
                    color = colors.pillBg,
                    border = BorderStroke(1.dp, colors.cardBorder)
                ) {
                    Text(
                        text = strings.planToTaskBtn,
                        color = colors.textSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                    )
                }
                GradientPillButton(
                    onClick = onStart,
                    horizontalPadding = 11.dp,
                    verticalPadding = 6.dp
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = strings.commonStart,
                        color = Color.White,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

@Composable
private fun PlannerTargetEditorDialog(
    existingTarget: PlannerTarget?,
    onDismiss: () -> Unit,
    onSave: (name: String, colorHex: Long, examDateKey: String, difficulty: SubjectDifficulty, totalHoursNeeded: Float, hoursCompleted: Float) -> Unit
) {
    val colors = StudyFlowTheme.colors
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val defaultExamKey = remember {
        val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 14) }
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
    }

    var name by remember(existingTarget) { mutableStateOf(existingTarget?.name.orEmpty()) }
    var colorHex by remember(existingTarget) {
        mutableLongStateOf(existingTarget?.colorHex ?: StudyFlowUiState.SUBJECT_PALETTE[1])
    }
    var examDateKey by remember(existingTarget) {
        mutableStateOf(existingTarget?.examDateKey ?: defaultExamKey)
    }
    var difficulty by remember(existingTarget) {
        mutableStateOf(existingTarget?.difficulty ?: SubjectDifficulty.MEDIUM)
    }
    var totalHoursText by remember(existingTarget) {
        mutableStateOf(formatHoursCompact(existingTarget?.totalHoursNeeded ?: 12f))
    }
    var doneHoursText by remember(existingTarget) {
        mutableStateOf(formatHoursCompact(existingTarget?.hoursCompleted ?: 0f))
    }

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
                        text = if (existingTarget == null) strings.planAddEntry else strings.planEditTarget,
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

                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 30) name = it },
                    label = { Text(strings.tasksSubjectLabel) },
                    placeholder = { Text(strings.timerSubjectPlaceholder) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = plannerTextFieldColors()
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
                                    { _, year, month, dayOfMonth ->
                                        val picked = Calendar.getInstance().apply {
                                            set(year, month, dayOfMonth, 12, 0, 0)
                                        }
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
                            Icon(
                                imageVector = Icons.Rounded.CalendarToday,
                                contentDescription = null,
                                tint = colors.accentStart,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = formatExamDateLabel(examDateKey),
                                color = colors.textPrimary,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                // Difficulty selector
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(strings.planDifficultyMedium, color = colors.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SubjectDifficulty.entries.forEach { d ->
                            val selected = d == difficulty
                            val dColor = Color(d.colorHex)
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(50))
                                    .clickable { difficulty = d },
                                shape = RoundedCornerShape(50),
                                color = if (selected) dColor.copy(alpha = 0.22f) else colors.pillBg,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) dColor else colors.cardBorder
                                )
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = strings.difficultyLabel(d),
                                        color = if (selected) dColor else colors.textSecondary,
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

                // Hours Needed & Completed
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = totalHoursText,
                        onValueChange = { totalHoursText = it.filter { ch -> ch.isDigit() || ch == '.' }.take(5) },
                        label = { Text(strings.planHoursNeeded, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        colors = plannerTextFieldColors()
                    )
                    OutlinedTextField(
                        value = doneHoursText,
                        onValueChange = { doneHoursText = it.filter { ch -> ch.isDigit() || ch == '.' }.take(5) },
                        label = { Text(strings.planHoursDone, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        colors = plannerTextFieldColors()
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))
                GradientPillButton(
                    enabled = name.isNotBlank(),
                    onClick = {
                        val total = (totalHoursText.toFloatOrNull() ?: 10f).coerceIn(0.5f, 500f)
                        val done = (doneHoursText.toFloatOrNull() ?: 0f).coerceIn(0f, total)
                        onSave(name.trim(), colorHex, examDateKey, difficulty, total, done)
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
private fun plannerTextFieldColors() = OutlinedTextFieldDefaults.colors(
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

private fun computeDaysUntil(examDateKey: String): Int {
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    return try {
        val todayStr = fmt.format(Calendar.getInstance().time)
        val today = fmt.parse(todayStr) ?: return 14
        val target = fmt.parse(examDateKey) ?: return 14
        ((target.time - today.time) / 86_400_000L).toInt()
    } catch (_: Exception) {
        14
    }
}

private fun formatExamDateLabel(dayKey: String): String {
    return try {
        val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(dayKey) ?: return dayKey
        SimpleDateFormat("EEE, MMM d, yyyy", Locale.US).format(parsed)
    } catch (_: Exception) {
        dayKey
    }
}

private fun formatHoursCompact(hours: Float): String {
    val rounded = (hours * 10f).roundToInt() / 10f
    return if (rounded % 1f == 0f) "${rounded.toInt()}" else "$rounded"
}
