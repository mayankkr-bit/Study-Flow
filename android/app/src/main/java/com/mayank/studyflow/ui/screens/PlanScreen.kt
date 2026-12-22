package com.mayank.studyflow.ui.screens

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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.mayank.studyflow.data.PlanDifficulty
import com.mayank.studyflow.data.SUBJECT_COLOR_SWATCHES
import com.mayank.studyflow.data.StudyFlowState
import com.mayank.studyflow.data.StudyPlanSubject
import com.mayank.studyflow.data.daysBetweenIso
import com.mayank.studyflow.data.formatIsoDate
import com.mayank.studyflow.ui.theme.CornerSpreadPill
import com.mayank.studyflow.ui.theme.GlassCard
import com.mayank.studyflow.ui.theme.LocalStudyPalette
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private data class PlannedBlock(val dateIso: String, val subject: StudyPlanSubject, val hours: Float)

@Composable
fun PlanScreen(
    state: StudyFlowState,
    onScrollingChanged: (Boolean) -> Unit,
    onUpdateConfig: (Float, Set<Int>) -> Unit,
    onAddPlanSubject: (String, String, PlanDifficulty, Int, Long) -> Unit,
    onRemovePlanSubject: (String) -> Unit,
    onToggleBlockDone: (String, String) -> Unit,
    onStartPlannedBlock: (StudyPlanSubject, Float) -> Unit,
    onClearPlan: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalStudyPalette.current
    val scroll = rememberScrollState()
    LaunchedEffect(scroll.isScrollInProgress) { onScrollingChanged(scroll.isScrollInProgress) }

    var showAddDialog by remember { mutableStateOf(false) }

    // Adaptive schedule computation across next 7 days + shortage check
    val schedule = remember(state.planSubjects, state.planDailyHours, state.planRestDays, state.planCompletedBlocks, state.todayIso) {
        val blocksByDate = linkedMapOf<String, MutableList<PlannedBlock>>()
        var shortageHours = 0f
        var rebalancedMissed = false
        val cal = Calendar.getInstance()
        val activeSubjects = state.planSubjects.filter { daysBetweenIso(state.todayIso, it.examDateIso) >= 0 }

        // Weighted total need
        var remainingNeed = activeSubjects.associate { it.id to (it.hoursNeeded * it.difficulty.multiplier) }.toMutableMap()
        if (state.planCompletedBlocks.any { it.substringBefore("|") < state.todayIso }) rebalancedMissed = true

        // Walk next 7 days allocating daily hours proportional to urgency (remaining / daysLeft)
        for (dayOffset in 0 until 7) {
            val dCal = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, dayOffset) }
            val iso = formatIsoDate(dCal)
            val dow = dCal.get(Calendar.DAY_OF_WEEK)
            val dayList = mutableListOf<PlannedBlock>()
            if (dow !in state.planRestDays && activeSubjects.isNotEmpty()) {
                val eligible = activeSubjects.filter { daysBetweenIso(iso, it.examDateIso) >= 0 && (remainingNeed[it.id] ?: 0f) > 0.1f }
                val totalWeight = eligible.sumOf { s ->
                    val dLeft = daysBetweenIso(iso, s.examDateIso).coerceAtLeast(1)
                    ((remainingNeed[s.id] ?: 0f) / dLeft).toDouble()
                }.toFloat()
                if (totalWeight > 0f) {
                    var budget = state.planDailyHours
                    eligible.sortedBy { it.examDateIso }.forEach { s ->
                        if (budget <= 0.1f) return@forEach
                        val dLeft = daysBetweenIso(iso, s.examDateIso).coerceAtLeast(1)
                        val w = (remainingNeed[s.id] ?: 0f) / dLeft
                        val alloc = ((w / totalWeight) * state.planDailyHours)
                            .coerceAtMost(remainingNeed[s.id] ?: 0f)
                            .coerceAtMost(budget)
                        if (alloc >= 0.25f) {
                            dayList.add(PlannedBlock(iso, s, (alloc * 2).toInt() / 2f))
                            remainingNeed[s.id] = ((remainingNeed[s.id] ?: 0f) - alloc).coerceAtLeast(0f)
                            budget -= alloc
                        }
                    }
                }
            }
            blocksByDate[iso] = dayList
        }

        // Feasibility check before each exam
        activeSubjects.forEach { s ->
            val dLeft = daysBetweenIso(state.todayIso, s.examDateIso).coerceAtLeast(1)
            var studyDays = 0
            for (i in 0 until dLeft) {
                val dc = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, i) }
                if (dc.get(Calendar.DAY_OF_WEEK) !in state.planRestDays) studyDays++
            }
            val need = s.hoursNeeded * s.difficulty.multiplier
            val cap = studyDays * state.planDailyHours
            if (need > cap) shortageHours += (need - cap)
        }
        Triple(blocksByDate, shortageHours, rebalancedMissed)
    }

    val blocksByDate = schedule.first
    val shortageHours = schedule.second
    val rebalanced = schedule.third
    val todaysBlocks = blocksByDate[state.todayIso].orEmpty()
    val dayNames = listOf(Calendar.SUNDAY to "Su", Calendar.MONDAY to "Mo", Calendar.TUESDAY to "Tu", Calendar.WEDNESDAY to "We", Calendar.THURSDAY to "Th", Calendar.FRIDAY to "Fr", Calendar.SATURDAY to "Sa")
    val previewFmt = SimpleDateFormat("EEE, MMM d", Locale.US)

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Planner Settings Card (Daily hours 1-12h + Rest Days)
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Adaptive Study Planner", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = p.textPrimary)
                if (state.planSubjects.isNotEmpty()) {
                    Text(
                        "Clear Plan",
                        fontSize = 11.5.sp, color = Color(0xFFF43F5E), fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable { onClearPlan() }
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Daily Study Hours", fontSize = 12.sp, color = p.textMuted)
                Text("${state.planDailyHours.toInt()}h / day", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = p.accent)
            }
            Slider(
                value = state.planDailyHours,
                onValueChange = { onUpdateConfig(it.toInt().toFloat(), state.planRestDays) },
                valueRange = 1f..12f,
                steps = 10,
                colors = SliderDefaults.colors(thumbColor = p.accent, activeTrackColor = p.accent)
            )
            Text("Rest Days", fontSize = 11.5.sp, color = p.textMuted)
            Spacer(Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                dayNames.forEach { (dow, lbl) ->
                    val isRest = dow in state.planRestDays
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isRest) Color(0xFFF43F5E).copy(alpha = 0.24f) else p.cardAlt)
                            .border(1.dp, if (isRest) Color(0xFFF43F5E) else p.border, RoundedCornerShape(10.dp))
                            .clickable {
                                val next = if (isRest) state.planRestDays - dow else state.planRestDays + dow
                                onUpdateConfig(state.planDailyHours, next)
                            }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(lbl, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (isRest) Color(0xFFFDA4AF) else p.textPrimary)
                    }
                }
            }
        }

        // Feasibility Banner / Shortage warning / Rebalance notice
        if (state.planSubjects.isNotEmpty()) {
            val isShort = shortageHours > 0.2f
            GlassCard(
                borderColor = if (isShort) Color(0xFFF59E0B).copy(alpha = 0.6f) else Color(0xFF10B981).copy(alpha = 0.55f),
                contentPadding = PaddingValues(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        if (isShort) Icons.Rounded.Warning else Icons.Rounded.Check,
                        null,
                        tint = if (isShort) Color(0xFFFBBF24) else Color(0xFF34D399)
                    )
                    Text(
                        text = if (isShort) "Shortage of ~${shortageHours.toInt()}h before exams. Raise daily hours or reduce rest days."
                        else "Your plan fits before every exam!${if (rebalanced) " Rebalanced for missed days." else ""}",
                        fontSize = 12.sp, color = p.textPrimary
                    )
                }
            }
        }

        // Subject / Exam Plan Entries
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Subjects & Exam Targets", fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = p.textPrimary)
            CornerSpreadPill(onClick = { showAddDialog = true }, contentPadding = PaddingValues(horizontal = 13.dp, vertical = 7.dp)) {
                Icon(Icons.Rounded.Add, null, tint = Color.White, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text("Add Entry", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }

        if (state.planSubjects.isEmpty()) {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Add subjects with exam dates, difficulty, and hours needed. StudyFlow builds your adaptive daily blocks automatically.", fontSize = 12.5.sp, color = p.textMuted)
            }
        } else {
            state.planSubjects.forEach { ps ->
                val dLeft = daysBetweenIso(state.todayIso, ps.examDateIso)
                GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(12.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                            Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(Color(ps.colorHex)))
                            Column {
                                Text(ps.name, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = p.textPrimary)
                                Text("${ps.difficulty.label} · ${ps.hoursNeeded}h · Exam ${ps.examDateIso} (${if (dLeft >= 0) "${dLeft}d left" else "past"})", fontSize = 11.sp, color = p.textMuted)
                            }
                        }
                        IconButton(onClick = { onRemovePlanSubject(ps.id) }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Rounded.Delete, null, tint = Color(0xFFF43F5E), modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }

        // Today's Blocks (Start & offline Check-off)
        if (todaysBlocks.isNotEmpty()) {
            Text("Today's Study Blocks", fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = p.textPrimary)
            todaysBlocks.forEach { blk ->
                val key = "${blk.dateIso}|${blk.subject.id}"
                val done = key in state.planCompletedBlocks
                GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(12.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(if (done) Color(0xFF10B981) else Color.Transparent)
                                    .border(2.dp, if (done) Color(0xFF10B981) else Color(blk.subject.colorHex), CircleShape)
                                    .clickable { onToggleBlockDone(blk.dateIso, blk.subject.id) },
                                contentAlignment = Alignment.Center
                            ) { if (done) Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(14.dp)) }
                            Column {
                                Text(blk.subject.name, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = p.textPrimary)
                                Text("${blk.hours}h scheduled today", fontSize = 11.sp, color = p.textMuted)
                            }
                        }
                        CornerSpreadPill(
                            onClick = { onStartPlannedBlock(blk.subject, blk.hours) },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(14.dp))
                            Text("Start", color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Next 7 Days Preview
        if (state.planSubjects.isNotEmpty()) {
            Text("Next 7 Days Preview", fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = p.textPrimary)
            GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(12.dp)) {
                val cal = Calendar.getInstance()
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    for (i in 0 until 7) {
                        val dc = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, i) }
                        val iso = formatIsoDate(dc)
                        val isRest = dc.get(Calendar.DAY_OF_WEEK) in state.planRestDays
                        val blks = blocksByDate[iso].orEmpty()
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(if (i == 0) "Today" else previewFmt.format(dc.time), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = p.textPrimary, modifier = Modifier.width(100.dp))
                            Text(
                                text = if (isRest) "Rest Day" else if (blks.isEmpty()) "Free" else blks.joinToString(" · ") { "${it.subject.name} ${it.hours}h" },
                                fontSize = 11.5.sp,
                                color = if (isRest) Color(0xFFFDA4AF) else p.textMuted,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))
    }

    if (showAddDialog) {
        var name by remember { mutableStateOf("") }
        var examDate by remember {
            val c = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 21) }
            mutableStateOf(formatIsoDate(c))
        }
        var hours by remember { mutableStateOf("12") }
        var diff by remember { mutableStateOf(PlanDifficulty.MEDIUM) }
        var colorHex by remember { mutableStateOf(SUBJECT_COLOR_SWATCHES[state.planSubjects.size % SUBJECT_COLOR_SWATCHES.size]) }

        Dialog(onDismissRequest = { showAddDialog = false }) {
            GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(18.dp)) {
                Text("Add Plan Entry", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = p.textPrimary)
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Subject / Topic") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = examDate, onValueChange = { examDate = it }, label = { Text("Exam (yyyy-MM-dd)") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = hours, onValueChange = { hours = it.filter(Char::isDigit).take(3) }, label = { Text("Hours") }, singleLine = true, modifier = Modifier.width(82.dp))
                }
                Spacer(Modifier.height(8.dp))
                Text("Difficulty", fontSize = 11.5.sp, color = p.textMuted)
                Spacer(Modifier.height(5.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PlanDifficulty.entries.forEach { d ->
                        val sel = diff == d
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (sel) p.accent.copy(alpha = 0.22f) else p.cardAlt)
                                .border(BorderStroke(1.dp, if (sel) p.accent else p.border), RoundedCornerShape(10.dp))
                                .clickable { diff = d }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) { Text(d.label, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = if (sel) p.accent else p.textPrimary) }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(modifier = Modifier.clip(RoundedCornerShape(50)).background(p.cardAlt).clickable { showAddDialog = false }.padding(horizontal = 18.dp, vertical = 11.dp)) {
                        Text("Cancel", color = p.textMuted)
                    }
                    CornerSpreadPill(
                        onClick = {
                            if (name.isNotBlank()) {
                                onAddPlanSubject(name, examDate, diff, hours.toIntOrNull() ?: 10, colorHex)
                                showAddDialog = false
                            }
                        },
                        modifier = Modifier.weight(1f), contentPadding = PaddingValues(vertical = 11.dp)
                    ) { Text("Add", color = Color.White, fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}
