package com.mayank.studyflow.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.mayank.studyflow.data.AutoBlockSchedule
import com.mayank.studyflow.data.BlockerSettings
import com.mayank.studyflow.data.BlockerStore
import com.mayank.studyflow.data.ScreenTimeSummary
import com.mayank.studyflow.ui.theme.GlassCard
import com.mayank.studyflow.ui.theme.GradientPillButton
import com.mayank.studyflow.ui.theme.LocalAppStrings
import com.mayank.studyflow.ui.theme.LocalHapticsHelper
import com.mayank.studyflow.ui.theme.StudyFlowTheme
import java.util.Calendar
import java.util.UUID

@Composable
internal fun BlockerSchedulesTab(
    settings: BlockerSettings,
    lockedByStrict: Boolean,
    onUpdateSettings: (BlockerSettings) -> Unit,
    onRequestProtectedChange: (String, () -> Unit) -> Unit
) {
    val colors = StudyFlowTheme.colors
    val strings = LocalAppStrings.current
    val haptics = LocalHapticsHelper.current

    var showCreator by remember { mutableStateOf(false) }
    var draftLabel by remember { mutableStateOf("") }
    var draftStartHour by remember { mutableIntStateOf(6) }
    var draftStartMin by remember { mutableIntStateOf(0) }
    var draftEndHour by remember { mutableIntStateOf(9) }
    var draftEndMin by remember { mutableIntStateOf(0) }
    var draftDays by remember {
        mutableStateOf(
            setOf(
                Calendar.MONDAY, Calendar.TUESDAY, Calendar.WEDNESDAY,
                Calendar.THURSDAY, Calendar.FRIDAY, Calendar.SATURDAY
            )
        )
    }

    val activeSchedule = remember(settings.schedules) {
        BlockerStore.getActiveScheduleNow(settings)
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Overview + Quick Presets
        GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.accentStart.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = colors.accentStart,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.blockerSchedulesTitle,
                            color = colors.textPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = strings.blockerSchedulesSub,
                            color = colors.textSecondary,
                            fontSize = 11.5.sp,
                            lineHeight = 15.sp
                        )
                    }
                }

                if (activeSchedule != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF10B981).copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = Color(0xFF10B981),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "${strings.blockerScheduleActiveNow}: ${activeSchedule.label}",
                                color = Color(0xFF10B981),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Text(
                    text = strings.blockerSchedulePresetsLabel,
                    color = colors.textSecondary,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BlockerStore.SCHEDULE_PRESETS.forEach { preset ->
                        val exists = settings.schedules.any { it.id == preset.id }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (exists) colors.accentStart.copy(alpha = 0.14f) else colors.cardSurfaceElevated,
                            border = BorderStroke(
                                1.dp,
                                if (exists) colors.accentStart else colors.cardBorder
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable(enabled = !lockedByStrict && !exists) {
                                    haptics.confirm()
                                    onUpdateSettings(settings.copy(schedules = settings.schedules + preset))
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = if (exists) Icons.Rounded.CheckCircle else Icons.Rounded.Add,
                                    contentDescription = null,
                                    tint = if (exists) colors.accentStart else colors.textPrimary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "${preset.label} · ${BlockerStore.formatScheduleTime(preset.startMinutes)}–${BlockerStore.formatScheduleTime(preset.endMinutes)}",
                                    color = if (exists) colors.accentStart else colors.textPrimary,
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
        }

        // Existing Schedules
        if (settings.schedules.isEmpty()) {
            GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(18.dp)) {
                Text(
                    text = strings.blockerScheduleEmpty,
                    color = colors.textSecondary,
                    fontSize = 12.5.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        } else {
            settings.schedules.forEach { schedule ->
                val isNow = activeSchedule?.id == schedule.id
                GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = schedule.label,
                                    color = colors.textPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (isNow) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = Color(0xFF10B981).copy(alpha = 0.16f)
                                    ) {
                                        Text(
                                            text = strings.blockerScheduleLiveBadge,
                                            color = Color(0xFF10B981),
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "${BlockerStore.formatScheduleTime(schedule.startMinutes)} – ${BlockerStore.formatScheduleTime(schedule.endMinutes)} · ${BlockerStore.formatDaysShort(schedule.daysOfWeek)}",
                                color = colors.textSecondary,
                                fontSize = 11.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (lockedByStrict) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = Color(0xFFE11D48),
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            Switch(
                                checked = schedule.enabled,
                                onCheckedChange = { enable ->
                                    haptics.tap()
                                    if (enable) {
                                        val next = settings.schedules.map {
                                            if (it.id == schedule.id) it.copy(enabled = true) else it
                                        }
                                        onUpdateSettings(settings.copy(schedules = next))
                                    } else {
                                        onRequestProtectedChange(schedule.label) {
                                            val next = settings.schedules.map {
                                                if (it.id == schedule.id) it.copy(enabled = false) else it
                                            }
                                            onUpdateSettings(settings.copy(schedules = next))
                                        }
                                    }
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = colors.accentStart
                                )
                            )
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        haptics.tap()
                                        if (schedule.enabled) {
                                            onRequestProtectedChange(schedule.label) {
                                                onUpdateSettings(
                                                    settings.copy(schedules = settings.schedules.filterNot { it.id == schedule.id })
                                                )
                                            }
                                        } else {
                                            onUpdateSettings(
                                                settings.copy(schedules = settings.schedules.filterNot { it.id == schedule.id })
                                            )
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = strings.commonCancel,
                                    tint = colors.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Custom Schedule Creator
        if (!showCreator) {
            GradientPillButton(
                onClick = {
                    haptics.tap()
                    showCreator = true
                },
                enabled = !lockedByStrict,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = strings.blockerScheduleAddBtn,
                    color = Color.White,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false
                )
            }
        } else {
            GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = strings.blockerScheduleAddBtn,
                        color = colors.textPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedTextField(
                        value = draftLabel,
                        onValueChange = { draftLabel = it.take(36) },
                        placeholder = { Text(strings.blockerScheduleNameHint, fontSize = 12.5.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.accentStart,
                            unfocusedBorderColor = colors.cardBorder,
                            focusedTextColor = colors.textPrimary,
                            unfocusedTextColor = colors.textPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TimeStepperBox(
                            label = strings.blockerScheduleStartLabel,
                            minutes = draftStartHour * 60 + draftStartMin,
                            onStep = { delta ->
                                val total = ((draftStartHour * 60 + draftStartMin + delta) % 1440 + 1440) % 1440
                                draftStartHour = total / 60
                                draftStartMin = total % 60
                            },
                            modifier = Modifier.weight(1f)
                        )
                        TimeStepperBox(
                            label = strings.blockerScheduleEndLabel,
                            minutes = draftEndHour * 60 + draftEndMin,
                            onStep = { delta ->
                                val total = ((draftEndHour * 60 + draftEndMin + delta) % 1440 + 1440) % 1440
                                draftEndHour = total / 60
                                draftEndMin = total % 60
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    val dayItems = listOf(
                        Calendar.MONDAY to "M",
                        Calendar.TUESDAY to "T",
                        Calendar.WEDNESDAY to "W",
                        Calendar.THURSDAY to "T",
                        Calendar.FRIDAY to "F",
                        Calendar.SATURDAY to "S",
                        Calendar.SUNDAY to "S"
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        dayItems.forEach { (dow, short) ->
                            val selected = dow in draftDays
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) colors.accentStart else colors.pillBg)
                                    .border(
                                        1.dp,
                                        if (selected) colors.accentStart else colors.cardBorder,
                                        CircleShape
                                    )
                                    .clickable {
                                        haptics.tick()
                                        draftDays = if (selected && draftDays.size > 1) {
                                            draftDays - dow
                                        } else {
                                            draftDays + dow
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = short,
                                    color = if (selected) Color.White else colors.textSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TextButton(
                            onClick = { showCreator = false },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(strings.commonCancel, color = colors.textSecondary, fontWeight = FontWeight.SemiBold)
                        }
                        GradientPillButton(
                            onClick = {
                                haptics.confirm()
                                val item = AutoBlockSchedule(
                                    id = "sch_${UUID.randomUUID().toString().take(8)}",
                                    label = draftLabel.trim().ifBlank { "Focus Window" },
                                    startMinutes = draftStartHour * 60 + draftStartMin,
                                    endMinutes = draftEndHour * 60 + draftEndMin,
                                    daysOfWeek = draftDays,
                                    enabled = true
                                )
                                onUpdateSettings(settings.copy(schedules = settings.schedules + item))
                                draftLabel = ""
                                showCreator = false
                            },
                            modifier = Modifier.weight(1.4f)
                        ) {
                            Text(
                                text = strings.blockerScheduleSaveBtn,
                                color = Color.White,
                                fontSize = 13.sp,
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

@Composable
private fun TimeStepperBox(
    label: String,
    minutes: Int,
    onStep: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = StudyFlowTheme.colors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(colors.pillBg)
            .border(1.dp, colors.cardBorder, RoundedCornerShape(14.dp))
            .padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = label,
            color = colors.textSecondary,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = BlockerStore.formatScheduleTime(minutes),
            color = colors.textPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            softWrap = false
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(
                shape = CircleShape,
                color = colors.cardSurfaceElevated,
                border = BorderStroke(1.dp, colors.cardBorder),
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .clickable { onStep(-30) }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("-", color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
            }
            Surface(
                shape = CircleShape,
                color = colors.cardSurfaceElevated,
                border = BorderStroke(1.dp, colors.cardBorder),
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .clickable { onStep(30) }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("+", color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
internal fun BlockerScreenTimeTab(
    hasUsageAccess: Boolean,
    summary: ScreenTimeSummary,
    studyFlowTodayMinutes: Int,
    onOpenUsageAccessSettings: () -> Unit,
    iconMapper: (android.graphics.drawable.Drawable?) -> ImageBitmap?
) {
    val colors = StudyFlowTheme.colors
    val strings = LocalAppStrings.current
    val haptics = LocalHapticsHelper.current

    if (!hasUsageAccess) {
        GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(18.dp)) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(colors.accentStart.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Security,
                        contentDescription = null,
                        tint = colors.accentStart,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Text(
                    text = strings.usageDisclosureTitle,
                    color = colors.textPrimary,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = strings.usageDisclosureBody,
                    color = colors.textSecondary,
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(2.dp))
                GradientPillButton(
                    onClick = {
                        haptics.confirm()
                        onOpenUsageAccessSettings()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = strings.screenTimeEnableBtn,
                        color = Color.White,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
        return
    }

    val totalPhoneMins = summary.totalMinutes.coerceAtLeast(studyFlowTodayMinutes)
    val productiveMins = maxOf(summary.productiveMinutes, studyFlowTodayMinutes)
    val distractingMins = summary.distractingMinutes
    val otherMins = (totalPhoneMins - productiveMins - distractingMins).coerceAtLeast(0)

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Total Phone vs StudyFlow + Productive vs Distracting Ratio Ring
        GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF0EA5E9).copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Smartphone,
                            contentDescription = null,
                            tint = Color(0xFF0EA5E9),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = strings.screenTimeTitle,
                            color = colors.textPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = strings.screenTimeSubtitle,
                            color = colors.textSecondary,
                            fontSize = 11.5.sp
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    val prodColor = Color(0xFF10B981)
                    val distColor = Color(0xFFE11D48)
                    val otherColor = colors.cardBorder
                    Box(
                        modifier = Modifier.size(104.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.size(104.dp)) {
                            val strokeW = 12.dp.toPx()
                            val inset = strokeW / 2f
                            val arcSize = Size(size.width - strokeW, size.height - strokeW)
                            val topLeft = Offset(inset, inset)
                            val denom = (productiveMins + distractingMins + otherMins).coerceAtLeast(1).toFloat()
                            drawArc(
                                color = otherColor.copy(alpha = 0.55f),
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokeW)
                            )
                            var start = -90f
                            val prodSweep = (productiveMins / denom) * 360f
                            if (prodSweep > 1f) {
                                drawArc(
                                    color = prodColor,
                                    startAngle = start,
                                    sweepAngle = prodSweep,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = Stroke(width = strokeW, cap = StrokeCap.Butt)
                                )
                                start += prodSweep
                            }
                            val distSweep = (distractingMins / denom) * 360f
                            if (distSweep > 1f) {
                                drawArc(
                                    color = distColor,
                                    startAngle = start,
                                    sweepAngle = distSweep,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = Stroke(width = strokeW, cap = StrokeCap.Butt)
                                )
                            }
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = formatMinutesCompact(totalPhoneMins),
                                color = colors.textPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                softWrap = false
                            )
                            Text(
                                text = strings.screenTimeTotalLabel,
                                color = colors.textSecondary,
                                fontSize = 9.5.sp,
                                maxLines = 1
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        RatioLegendRow(
                            color = Color(0xFF10B981),
                            label = strings.screenTimeProductiveLabel,
                            value = formatMinutesCompact(productiveMins)
                        )
                        RatioLegendRow(
                            color = Color(0xFFE11D48),
                            label = strings.screenTimeDistractingLabel,
                            value = formatMinutesCompact(distractingMins)
                        )
                        RatioLegendRow(
                            color = colors.textSecondary.copy(alpha = 0.5f),
                            label = strings.screenTimeOtherLabel,
                            value = formatMinutesCompact(otherMins)
                        )
                    }
                }
            }
        }

        // Top 6 Most-Used Apps
        GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.BarChart,
                        contentDescription = null,
                        tint = colors.accentStart,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = strings.screenTimeTop6Title,
                        color = colors.textPrimary,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (summary.topApps.isEmpty()) {
                    Text(
                        text = strings.screenTimeNoUsageYet,
                        color = colors.textSecondary,
                        fontSize = 12.5.sp
                    )
                } else {
                    val maxAppMins = summary.topApps.maxOf { it.minutesToday }.coerceAtLeast(1)
                    summary.topApps.forEach { app ->
                        val bmp = remember(app.packageName) { iconMapper(app.icon) }
                        val ratio = (app.minutesToday.toFloat() / maxAppMins.toFloat()).coerceIn(0.05f, 1f)
                        val barColor = when {
                            app.isProductive -> Color(0xFF10B981)
                            app.isDistracting -> Color(0xFFE11D48)
                            else -> colors.accentStart
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (bmp != null) {
                                Image(
                                    bitmap = bmp,
                                    contentDescription = app.label,
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(colors.pillBg),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Shield,
                                        contentDescription = null,
                                        tint = colors.textSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = app.label,
                                        color = colors.textPrimary,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = formatMinutesCompact(app.minutesToday),
                                        color = colors.textSecondary,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { ratio },
                                    color = barColor,
                                    trackColor = colors.pillBg,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(50))
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RatioLegendRow(color: Color, label: String, value: String) {
    val colors = StudyFlowTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Text(
                text = label,
                color = colors.textSecondary,
                fontSize = 11.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            text = value,
            color = colors.textPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
internal fun UnlockPhraseChallengeDialog(
    targetLabel: String,
    requiredPhrase: String,
    onConfirm: () -> Unit,
    onCancel: () -> Unit
) {
    val colors = StudyFlowTheme.colors
    val strings = LocalAppStrings.current
    var typed by remember { mutableStateOf("") }
    val normalizedTarget = requiredPhrase.trim().replace(Regex("\\s+"), " ").lowercase()
    val normalizedTyped = typed.trim().replace(Regex("\\s+"), " ").lowercase()
    val matches = normalizedTyped.isNotEmpty() && normalizedTyped == normalizedTarget

    Dialog(onDismissRequest = onCancel) {
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            elevated = true,
            contentPadding = PaddingValues(20.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = colors.accentStart,
                    modifier = Modifier.size(26.dp)
                )
                Text(
                    text = strings.unlockPhraseDialogTitle,
                    color = colors.textPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = strings.unlockPhraseDialogBodyFmt.format(targetLabel),
                    color = colors.textSecondary,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    textAlign = TextAlign.Center
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.pillBg,
                    border = BorderStroke(1.dp, colors.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = requiredPhrase,
                        color = colors.textPrimary,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(12.dp)
                    )
                }
                OutlinedTextField(
                    value = typed,
                    onValueChange = { typed = it },
                    placeholder = { Text(strings.unlockPhraseInputHint, fontSize = 12.sp) },
                    singleLine = false,
                    maxLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = if (matches) Color(0xFF10B981) else colors.accentStart,
                        unfocusedBorderColor = colors.cardBorder,
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                GradientPillButton(
                    onClick = { if (matches) onConfirm() },
                    enabled = matches,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = strings.blockerMindfulConfirmBtn,
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
                TextButton(onClick = onCancel) {
                    Text(strings.commonCancel, color = colors.textSecondary, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

private fun formatMinutesCompact(totalMins: Int): String {
    val safe = totalMins.coerceAtLeast(0)
    if (safe < 60) return "${safe}m"
    val h = safe / 60
    val m = safe % 60
    return if (m == 0) "${h}h" else "${h}h ${m}m"
}
