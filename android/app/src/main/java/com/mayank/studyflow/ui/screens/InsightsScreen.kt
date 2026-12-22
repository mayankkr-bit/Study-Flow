package com.mayank.studyflow.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mayank.studyflow.data.StudyFlowState
import com.mayank.studyflow.data.TimerMode
import com.mayank.studyflow.data.XpConfig
import com.mayank.studyflow.data.formatHoursMins
import com.mayank.studyflow.data.formatIsoDate
import com.mayank.studyflow.ui.theme.CornerSpreadPill
import com.mayank.studyflow.ui.theme.GlassCard
import com.mayank.studyflow.ui.theme.LocalStudyPalette
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private enum class InsightsRange(val label: String) { DAILY("Daily"), WEEKLY("Weekly"), MONTHLY("Monthly"), YEARLY("Yearly") }
private enum class DonutRange(val label: String, val days: Int) { D7("7d", 7), D30("30d", 30), ALL("All", 9999) }

@Composable
fun InsightsScreen(
    state: StudyFlowState,
    onScrollingChanged: (Boolean) -> Unit,
    onBuyFreeze: () -> Unit,
    onUseFreezeToday: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalStudyPalette.current
    val scroll = rememberScrollState()
    LaunchedEffect(scroll.isScrollInProgress) { onScrollingChanged(scroll.isScrollInProgress) }

    var range by remember { mutableStateOf(InsightsRange.WEEKLY) }
    var donutRange by remember { mutableStateOf(DonutRange.D30) }
    var selectedCompareDay by remember { mutableIntStateOf(-1) }
    var selectedHeatmapInfo by remember { mutableStateOf<String?>(null) }
    var selectedTaskBarDay by remember { mutableIntStateOf(-1) }

    val focusSessions = remember(state.sessions) { state.sessions.filter { it.mode != TimerMode.BREAK } }

    // Smart Tip
    val smartTip = remember(state.todayMinutes, state.currentStreak, state.hourMins) {
        val peakHour = state.hourMins.indices.maxByOrNull { state.hourMins[it] } ?: 9
        when {
            state.todayMinutes >= state.dailyGoalMinutes && state.dailyGoalMinutes > 0 -> "Goal hit today! Lock in your streak and rest well tonight."
            state.hourMins.sum() >= 60 -> "Peak window: around ${peakHour}:00. Schedule tough topics then."
            state.currentStreak >= 3 -> "Strong ${state.currentStreak}-day streak. Protect it with a Streak Freeze Shield!"
            else -> "Log even one 25m sprint today to spark your focus analytics."
        }
    }

    // Range bar chart data
    val (heroMins, barData, peakLabel) = remember(focusSessions, range) {
        val cal = Calendar.getInstance()
        val fmtDay = SimpleDateFormat("EEE", Locale.US)
        val fmtMon = SimpleDateFormat("MMM", Locale.US)
        val bars = mutableListOf<Pair<String, Int>>()
        var total = 0
        when (range) {
            InsightsRange.DAILY -> {
                val iso = formatIsoDate(cal)
                total = focusSessions.filter { it.dateIso == iso }.sumOf { it.minutes }
                val blocks = listOf("5-9a" to 5..8, "9-1p" to 9..12, "1-5p" to 13..16, "5-9p" to 17..20, "9p+" to 21..23)
                blocks.forEach { (lbl, hrs) ->
                    val sum = hrs.sumOf { h -> state.hourMins.getOrElse(h) { 0 } }
                    bars.add(lbl to sum)
                }
            }
            InsightsRange.WEEKLY -> {
                val temp = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -6) }
                for (i in 0 until 7) {
                    val iso = formatIsoDate(temp)
                    val m = focusSessions.filter { it.dateIso == iso }.sumOf { it.minutes }
                    total += m
                    bars.add(fmtDay.format(temp.time) to m)
                    temp.add(Calendar.DAY_OF_YEAR, 1)
                }
            }
            InsightsRange.MONTHLY -> {
                val temp = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -27) }
                for (w in 0 until 4) {
                    var sum = 0
                    for (d in 0 until 7) {
                        val iso = formatIsoDate(temp)
                        sum += focusSessions.filter { it.dateIso == iso }.sumOf { it.minutes }
                        temp.add(Calendar.DAY_OF_YEAR, 1)
                    }
                    total += sum
                    bars.add("W${w + 1}" to sum)
                }
            }
            InsightsRange.YEARLY -> {
                val temp = Calendar.getInstance().apply { add(Calendar.MONTH, -11) }
                for (i in 0 until 12) {
                    val pref = String.format(Locale.US, "%04d-%02d", temp.get(Calendar.YEAR), temp.get(Calendar.MONTH) + 1)
                    val sum = focusSessions.filter { it.dateIso.startsWith(pref) }.sumOf { it.minutes }
                    total += sum
                    bars.add(fmtMon.format(temp.time).take(1) to sum)
                    temp.add(Calendar.MONTH, 1)
                }
            }
        }
        val peak = bars.maxByOrNull { it.second }?.let { if (it.second > 0) "Peak: ${it.first} (${formatHoursMins(it.second)})" else "Peak: —" } ?: "Peak: —"
        Triple(total, bars, peak)
    }

    // This Week vs Last Week
    val weekCompare = remember(focusSessions) {
        val dayFmt = SimpleDateFormat("E", Locale.US)
        val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -6) }
        val thisWk = mutableListOf<Triple<String, Int, Int>>() // label, thisMin, lastMin
        for (i in 0 until 7) {
            val isoThis = formatIsoDate(cal)
            val prev = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -7) }
            val isoLast = formatIsoDate(prev)
            val mThis = focusSessions.filter { it.dateIso == isoThis }.sumOf { it.minutes }
            val mLast = focusSessions.filter { it.dateIso == isoLast }.sumOf { it.minutes }
            thisWk.add(Triple(dayFmt.format(cal.time).take(2), mThis, mLast))
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        thisWk
    }

    // Focus Score (Goals 50%, Streak 30%, Tasks 20%)
    val goalScore = (state.dailyGoalProgress * 50f).toInt().coerceIn(0, 50)
    val streakScore = ((state.currentStreak.toFloat() / 7f).coerceIn(0f, 1f) * 30f).toInt()
    val pendingCount = state.tasks.count { !it.completed }
    val doneCount = state.tasks.count { it.completed }
    val taskScore = if (pendingCount + doneCount == 0) 0 else ((doneCount.toFloat() / (pendingCount + doneCount)) * 20f).toInt()
    val focusScore = (goalScore + streakScore + taskScore).coerceIn(0, 100)

    // When You Focus Best (4 blocks)
    val timeBlocks = remember(state.hourMins) {
        fun sumRange(range: IntRange) = range.sumOf { state.hourMins.getOrElse(it) { 0 } }
        listOf(
            Triple("Morning", "5am–12pm", sumRange(5..11)),
            Triple("Afternoon", "12pm–5pm", sumRange(12..16)),
            Triple("Evening", "5pm–9pm", sumRange(17..20)),
            Triple("Late Night", "9pm–5am", sumRange(21..23) + sumRange(0..4))
        )
    }

    // Subject Donut
    val donutSlices = remember(focusSessions, state.subjects, donutRange) {
        val cutoff = Calendar.getInstance().apply {
            if (donutRange.days < 9000) add(Calendar.DAY_OF_YEAR, -donutRange.days)
            else set(2000, 0, 1)
        }
        val cutoffIso = formatIsoDate(cutoff)
        val filtered = focusSessions.filter { it.dateIso >= cutoffIso }
        val grouped = filtered.groupBy { it.subjectId }.mapValues { it.value.sumOf { s -> s.minutes } }
        val paletteFallback = listOf(0xFF14B8A6L, 0xFF38BDF8L, 0xFFF59E0BL, 0xFFF43F5EL, 0xFFA855F7L)
        grouped.entries.mapIndexed { idx, (sid, mins) ->
            val subj = state.subjects.firstOrNull { it.id == sid }
            Triple(subj?.name ?: "General", subj?.colorHex ?: paletteFallback[idx % paletteFallback.size], mins)
        }.sortedByDescending { it.third }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Smart Tips Strip
        GlassCard(contentPadding = PaddingValues(12.dp), borderColor = p.accent.copy(alpha = 0.4f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Lightbulb, null, tint = Color(0xFFFBBF24), modifier = Modifier.size(18.dp))
                Text(smartTip, fontSize = 12.sp, color = p.textPrimary, lineHeight = 16.sp)
            }
        }

        // Daily / Weekly / Monthly / Yearly Hero + Bar Chart
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                InsightsRange.entries.forEach { r ->
                    val sel = r == range
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(50))
                            .background(if (sel) p.accent.copy(alpha = 0.22f) else Color.Transparent)
                            .border(1.dp, if (sel) p.accent else Color.Transparent, RoundedCornerShape(50))
                            .clickable { range = r }
                            .padding(vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(r.label, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (sel) p.accent else p.textMuted)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                Column {
                    Text("${range.label} Focus", fontSize = 11.sp, color = p.textMuted)
                    Text(formatHoursMins(heroMins), fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, color = p.textPrimary)
                }
                Text(peakLabel, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = p.accent)
            }
            Spacer(Modifier.height(12.dp))
            val maxM = (barData.maxOfOrNull { it.second } ?: 0).coerceAtLeast(30).toFloat()
            Row(
                modifier = Modifier.fillMaxWidth().height(104.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                barData.forEach { (lbl, mins) ->
                    val frac = (mins / maxM).coerceIn(0.06f, 1f)
                    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.76f)
                                .height((78f * frac).dp)
                                .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                .background(
                                    if (mins > 0) Brush.verticalGradient(listOf(p.accent2, p.accent))
                                    else Brush.verticalGradient(listOf(p.textMuted.copy(alpha = 0.2f), p.textMuted.copy(alpha = 0.12f)))
                                )
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(lbl, fontSize = 9.sp, color = p.textMuted, maxLines = 1)
                    }
                }
            }
        }

        // Streak Freeze Shield (300 XP, max 3)
        GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = Color(0xFF38BDF8).copy(alpha = 0.45f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.AcUnit, null, tint = Color(0xFF38BDF8), modifier = Modifier.size(26.dp))
                    Column {
                        Text("Streak Freeze Shield (${state.streakFreezes}/${XpConfig.MAX_STREAK_FREEZES})", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = p.textPrimary)
                        Text("Protects your streak if you miss a day · ${XpConfig.STREAK_FREEZE_COST} XP each", fontSize = 11.sp, color = p.textMuted)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CornerSpreadPill(
                    onClick = onBuyFreeze,
                    enabled = state.streakFreezes < XpConfig.MAX_STREAK_FREEZES && state.spendableXp >= XpConfig.STREAK_FREEZE_COST,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 10.dp)
                ) {
                    Text(
                        if (state.streakFreezes >= XpConfig.MAX_STREAK_FREEZES) "Max Owned (3)" else "Buy Shield (300 XP)",
                        color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold
                    )
                }
                if (state.streakFreezes > 0 && state.todayIso !in state.frozenDates) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xFF38BDF8).copy(alpha = 0.18f))
                            .border(1.dp, Color(0xFF38BDF8), RoundedCornerShape(50))
                            .clickable { onUseFreezeToday() }
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) { Text("Freeze Today", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF7DD3FC)) }
                }
            }
        }

        // This Week vs Last Week (tappable)
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("This Week vs Last Week", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = p.textPrimary)
                val info = if (selectedCompareDay in weekCompare.indices) {
                    val d = weekCompare[selectedCompareDay]
                    "${d.first}: ${d.second}m vs ${d.third}m"
                } else "Tap bars"
                Text(info, fontSize = 11.sp, color = p.accent, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(10.dp))
            val cmpMax = weekCompare.maxOfOrNull { maxOf(it.second, it.third) }?.coerceAtLeast(30)?.toFloat() ?: 30f
            Row(modifier = Modifier.fillMaxWidth().height(92.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Bottom) {
                weekCompare.forEachIndexed { idx, (lbl, tMin, lMin) ->
                    Column(
                        modifier = Modifier.weight(1f).clickable { selectedCompareDay = idx },
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.Bottom) {
                            Box(
                                modifier = Modifier
                                    .width(8.dp)
                                    .height(((lMin / cmpMax) * 66f).coerceAtLeast(4f).dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(p.textMuted.copy(alpha = 0.35f))
                            )
                            Box(
                                modifier = Modifier
                                    .width(8.dp)
                                    .height(((tMin / cmpMax) * 66f).coerceAtLeast(4f).dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(if (idx == selectedCompareDay) p.accent2 else p.accent)
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(lbl, fontSize = 9.sp, color = p.textMuted)
                    }
                }
            }
        }

        // Focus Score Ring (50% Goals / 30% Streak / 20% Tasks)
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Box(modifier = Modifier.size(92.dp), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCircle(p.textMuted.copy(alpha = 0.2f), style = Stroke(width = 8.dp.toPx()))
                        drawArc(
                            brush = Brush.sweepGradient(listOf(p.accent, p.accent2, p.accent)),
                            startAngle = -90f,
                            sweepAngle = (focusScore / 100f) * 360f,
                            useCenter = false,
                            style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("$focusScore", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = p.textPrimary)
                        Text("/100", fontSize = 9.sp, color = p.textMuted)
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Focus Score", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = p.textPrimary)
                    ScoreBarRow("Goals (50%)", goalScore, 50, p.accent)
                    ScoreBarRow("Streak (30%)", streakScore, 30, Color(0xFFF97316))
                    ScoreBarRow("Tasks (20%)", taskScore, 20, p.accent2)
                }
            }
        }

        // 90-Day Activity Heatmap (tappable cells)
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("90-Day Activity Heatmap", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = p.textPrimary)
                Text(selectedHeatmapInfo ?: "Tap a cell", fontSize = 11.sp, color = p.accent)
            }
            Spacer(Modifier.height(10.dp))
            val heatDays = remember(focusSessions) {
                val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -89) }
                (0 until 90).map {
                    val iso = formatIsoDate(cal)
                    val m = focusSessions.filter { s -> s.dateIso == iso }.sumOf { s -> s.minutes }
                    cal.add(Calendar.DAY_OF_YEAR, 1)
                    iso to m
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                heatDays.chunked(15).forEach { row ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        row.forEach { (iso, mins) ->
                            val cellColor = when {
                                iso in state.frozenDates -> Color(0xFF38BDF8).copy(alpha = 0.72f)
                                mins == 0 -> p.textMuted.copy(alpha = 0.14f)
                                mins < 30 -> p.accent.copy(alpha = 0.35f)
                                mins < 90 -> p.accent.copy(alpha = 0.65f)
                                else -> p.accent
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(16.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(cellColor)
                                    .clickable { selectedHeatmapInfo = "$iso: ${formatHoursMins(mins)}" }
                            )
                        }
                    }
                }
            }
        }

        // When You Focus Best (4 blocks)
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("When You Focus Best", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = p.textPrimary)
            Spacer(Modifier.height(10.dp))
            val blockMax = (timeBlocks.maxOfOrNull { it.third } ?: 0).coerceAtLeast(1)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                timeBlocks.forEach { (name, span, mins) ->
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.width(88.dp)) {
                            Text(name, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = p.textPrimary)
                            Text(span, fontSize = 9.5.sp, color = p.textMuted)
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(10.dp)
                                .clip(RoundedCornerShape(50))
                                .background(p.textMuted.copy(alpha = 0.16f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth((mins.toFloat() / blockMax).coerceIn(if (mins > 0) 0.06f else 0f, 1f))
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(Brush.horizontalGradient(listOf(p.accent, p.accent2)))
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(formatHoursMins(mins), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = p.textPrimary, modifier = Modifier.width(44.dp))
                    }
                }
            }
        }

        // Tasks & Work Type + 7-Day Tasks Completed
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("Tasks & Work Type", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = p.textPrimary)
            Spacer(Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MiniInfoChip("Completed", "$doneCount", Color(0xFF10B981), Modifier.weight(1f))
                MiniInfoChip("Pending", "$pendingCount", Color(0xFFF59E0B), Modifier.weight(1f))
                MiniInfoChip("Timer Mode", "${state.sessions.count { it.mode == TimerMode.TIMER }}", p.accent2, Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            val taskDays = remember(state.tasks) {
                val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -6) }
                val f = SimpleDateFormat("E", Locale.US)
                (0 until 7).map {
                    val iso = formatIsoDate(cal)
                    val cnt = state.tasks.count { t -> t.completed && t.dueDateIso == iso }
                    val lbl = f.format(cal.time).take(2)
                    cal.add(Calendar.DAY_OF_YEAR, 1)
                    lbl to cnt
                }
            }
            val tMax = (taskDays.maxOfOrNull { it.second } ?: 0).coerceAtLeast(1).toFloat()
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("7-Day Tasks Completed", fontSize = 11.5.sp, color = p.textMuted)
                if (selectedTaskBarDay in taskDays.indices) {
                    Text("${taskDays[selectedTaskBarDay].first}: ${taskDays[selectedTaskBarDay].second}", fontSize = 11.sp, color = Color(0xFF10B981), fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth().height(54.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Bottom) {
                taskDays.forEachIndexed { idx, (lbl, cnt) ->
                    Column(modifier = Modifier.weight(1f).clickable { selectedTaskBarDay = idx }, horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.65f)
                                .height(((cnt / tMax) * 34f).coerceAtLeast(4f).dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (cnt > 0) Color(0xFF10B981) else p.textMuted.copy(alpha = 0.2f))
                        )
                        Text(lbl, fontSize = 9.sp, color = p.textMuted)
                    }
                }
            }
        }

        // Time by Subject Interactive Donut (7d / 30d / All)
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Time by Subject", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = p.textPrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    DonutRange.entries.forEach { dr ->
                        val sel = dr == donutRange
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (sel) p.accent.copy(alpha = 0.22f) else p.cardAlt)
                                .clickable { donutRange = dr }
                                .padding(horizontal = 9.dp, vertical = 4.dp)
                        ) { Text(dr.label, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = if (sel) p.accent else p.textMuted) }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            val totalDonut = donutSlices.sumOf { it.third }.coerceAtLeast(1)
            if (donutSlices.isEmpty()) {
                Text("Complete a focus session to see subject distribution.", fontSize = 12.sp, color = p.textMuted)
            } else {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Canvas(modifier = Modifier.size(104.dp)) {
                        var start = -90f
                        donutSlices.forEach { (_, hex, mins) ->
                            val sweep = (mins.toFloat() / totalDonut) * 360f
                            drawArc(
                                color = Color(hex),
                                startAngle = start,
                                sweepAngle = sweep.coerceAtLeast(2f),
                                useCenter = false,
                                topLeft = Offset(8.dp.toPx(), 8.dp.toPx()),
                                size = Size(size.width - 16.dp.toPx(), size.height - 16.dp.toPx()),
                                style = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Butt)
                            )
                            start += sweep
                        }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        donutSlices.take(5).forEach { (name, hex, mins) ->
                            val pct = ((mins.toFloat() / totalDonut) * 100f).toInt()
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(Color(hex)))
                                    Text(name, fontSize = 12.sp, color = p.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Text("$pct% · ${formatHoursMins(mins)}", fontSize = 11.sp, color = p.textMuted, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }

        // Session History
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("Recent Session History", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = p.textPrimary)
            Spacer(Modifier.height(8.dp))
            if (state.sessions.isEmpty()) {
                Text("No sessions logged yet.", fontSize = 12.sp, color = p.textMuted)
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    state.sessions.take(12).forEach { ses ->
                        val subj = state.subjects.firstOrNull { it.id == ses.subjectId }
                        Row(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(p.cardAlt).padding(horizontal = 12.dp, vertical = 9.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                val dotColor = if (subj != null) Color(subj.colorHex) else p.accent
                                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(dotColor))
                                Column {
                                    Text(subj?.name ?: ses.mode.label, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = p.textPrimary)
                                    Text(ses.dateIso, fontSize = 10.sp, color = p.textMuted)
                                }
                            }
                            Text("${ses.minutes}m", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = p.accent)
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun ScoreBarRow(label: String, value: Int, max: Int, color: Color) {
    val p = LocalStudyPalette.current
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, fontSize = 10.5.sp, color = p.textMuted, modifier = Modifier.width(74.dp))
        Box(modifier = Modifier.weight(1f).height(6.dp).clip(RoundedCornerShape(50)).background(p.textMuted.copy(alpha = 0.16f))) {
            Box(modifier = Modifier.fillMaxWidth((value.toFloat() / max).coerceIn(0f, 1f)).height(6.dp).clip(RoundedCornerShape(50)).background(color))
        }
        Text("$value", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = color)
    }
}

@Composable
private fun MiniInfoChip(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    val p = LocalStudyPalette.current
    Column(
        modifier = modifier.clip(RoundedCornerShape(12.dp)).background(color.copy(alpha = 0.14f)).padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = color)
        Text(label, fontSize = 10.sp, color = p.textMuted)
    }
}
