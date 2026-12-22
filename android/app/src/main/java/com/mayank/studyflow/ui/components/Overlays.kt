package com.mayank.studyflow.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.mayank.studyflow.audio.SoundEngine
import com.mayank.studyflow.data.AmbientSound
import com.mayank.studyflow.data.AppLanguage
import com.mayank.studyflow.data.BuddySkin
import com.mayank.studyflow.data.ChimeSound
import com.mayank.studyflow.data.ExamImportance
import com.mayank.studyflow.data.SUBJECT_COLOR_SWATCHES
import com.mayank.studyflow.data.StreakRescueInfo
import com.mayank.studyflow.data.StudyFlowState
import com.mayank.studyflow.data.StudyTask
import com.mayank.studyflow.data.TimerMode
import com.mayank.studyflow.data.daysBetweenIso
import com.mayank.studyflow.data.formatHoursMins
import com.mayank.studyflow.data.formatIsoDate
import com.mayank.studyflow.ui.theme.CornerSpreadPill
import com.mayank.studyflow.ui.theme.GlassCard
import com.mayank.studyflow.ui.theme.LocalStudyPalette
import java.util.Calendar
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** Lightweight 60fps Canvas confetti celebration burst. */
@Composable
fun ConfettiBurstCanvas(modifier: Modifier = Modifier) {
    val progress = remember { Animatable(0f) }
    val particles = remember {
        val rng = Random(42)
        val colors = listOf(
            Color(0xFF14B8A6), Color(0xFF38BDF8), Color(0xFFF59E0B),
            Color(0xFFF43F5E), Color(0xFFA855F7), Color(0xFF10B981), Color(0xFFFDE047)
        )
        List(52) {
            Triple(
                rng.nextFloat(),
                rng.nextFloat() * 0.45f,
                Pair(colors[it % colors.size], (rng.nextFloat() - 0.5f) * 1.4f)
            )
        }
    }
    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(2200, easing = LinearEasing))
    }
    val t = progress.value
    Canvas(modifier = modifier.fillMaxSize()) {
        particles.forEachIndexed { idx, (startX, speed, meta) ->
            val (col, drift) = meta
            val x = (startX + drift * t * 0.35f) * size.width
            val y = ((t * (0.9f + speed)) - 0.1f) * size.height
            val alpha = (1f - t).coerceIn(0f, 1f)
            if (idx % 2 == 0) {
                drawCircle(col.copy(alpha = alpha), radius = 5.dp.toPx(), center = Offset(x, y))
            } else {
                drawRect(col.copy(alpha = alpha), Offset(x, y), Size(8.dp.toPx(), 4.dp.toPx()))
            }
        }
    }
}

/** First-run 6-language picker overlay. */
@Composable
fun LanguagePickerOverlay(
    selected: AppLanguage,
    onPick: (AppLanguage) -> Unit
) {
    val p = LocalStudyPalette.current
    var current by remember { mutableStateOf(selected) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xF5040914))
            .padding(22.dp),
        contentAlignment = Alignment.Center
    ) {
        GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(22.dp)) {
            Text(
                text = "Welcome to StudyFlow",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = p.textPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Choose your preferred language to begin",
                fontSize = 13.sp,
                color = p.textMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(18.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                AppLanguage.entries.chunked(2).forEach { pair ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        pair.forEach { lang ->
                            val isSel = current == lang
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (isSel) p.accent.copy(alpha = 0.22f) else p.cardAlt)
                                    .border(BorderStroke(1.2.dp, if (isSel) p.accent else p.border), RoundedCornerShape(14.dp))
                                    .clickable { current = lang }
                                    .padding(horizontal = 14.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(lang.nativeName, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = p.textPrimary)
                                    Text(lang.flag, fontSize = 10.sp, color = p.textMuted)
                                }
                                if (isSel) {
                                    Icon(Icons.Rounded.Check, null, tint = p.accent, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
            CornerSpreadPill(
                onClick = { onPick(current) },
                showSheen = true,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Continue", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
        }
    }
}

/** 3-Frame Animated Onboarding: Buddy Guide -> Daily Goal -> Exam Target + Confetti. */
@Composable
fun OnboardingOverlay(
    initialGoalMinutes: Int,
    todayIso: String,
    onComplete: (goalMin: Int, examTitle: String?, examDateIso: String?, importance: ExamImportance) -> Unit
) {
    val p = LocalStudyPalette.current
    var step by remember { mutableIntStateOf(0) }
    var goalMinutes by remember { mutableIntStateOf(initialGoalMinutes.coerceIn(60, 600)) }
    var examTitle by remember { mutableStateOf("") }
    var daysAhead by remember { mutableIntStateOf(30) }
    var importance by remember { mutableStateOf(ExamImportance.HIGH) }
    var showConfetti by remember { mutableStateOf(false) }

    val targetExamIso = remember(daysAhead) {
        val c = Calendar.getInstance()
        c.add(Calendar.DAY_OF_YEAR, daysAhead)
        formatIsoDate(c)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xF2040914))
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        if (showConfetti) {
            ConfettiBurstCanvas()
        }
        GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(22.dp)) {
            // Step dots
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (i in 0..2) {
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .height(6.dp)
                            .width(if (i == step) 26.dp else 8.dp)
                            .clip(RoundedCornerShape(50))
                            .background(if (i <= step) p.accent else p.textMuted.copy(alpha = 0.25f))
                    )
                }
            }
            Spacer(Modifier.height(16.dp))

            AnimatedContent(targetState = step, label = "onboardStep") { s ->
                when (s) {
                    0 -> Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        StudyBuddyRobotCanvas(
                            goalProgress = 0.65f, level = 2, todayMinutes = 60, streak = 7,
                            skin = BuddySkin.HEADPHONES, mood = BuddyMood.COMPLETED,
                            accent = p.accent, accent2 = p.accent2,
                            modifier = Modifier.size(96.dp)
                        )
                        Text("Meet Your Study Buddy", fontSize = 21.sp, fontWeight = FontWeight.Bold, color = p.textPrimary, textAlign = TextAlign.Center)
                        Text(
                            "Drag Buddy anywhere on screen. Tap anytime for smart tips, break coaching, and streak cheers. Level up to unlock skins, clocks, and wallpapers!",
                            fontSize = 13.sp, color = p.textMuted, textAlign = TextAlign.Center, lineHeight = 19.sp
                        )
                    }
                    1 -> Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Set Your Daily Study Goal", fontSize = 21.sp, fontWeight = FontWeight.Bold, color = p.textPrimary, textAlign = TextAlign.Center)
                        Text(formatHoursMins(goalMinutes), fontSize = 36.sp, fontWeight = FontWeight.ExtraBold, color = p.accent)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(120 to "2h", 240 to "4h", 360 to "6h", 480 to "8h").forEach { (mins, lbl) ->
                                val active = goalMinutes == mins
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (active) p.accent.copy(alpha = 0.24f) else p.cardAlt)
                                        .border(BorderStroke(1.dp, if (active) p.accent else p.border), RoundedCornerShape(14.dp))
                                        .clickable { goalMinutes = mins }
                                        .padding(vertical = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(lbl, fontWeight = FontWeight.Bold, color = if (active) p.accent else p.textPrimary)
                                }
                            }
                        }
                        Slider(
                            value = goalMinutes.toFloat(),
                            onValueChange = { goalMinutes = (it / 15f).toInt() * 15 },
                            valueRange = 30f..600f,
                            colors = SliderDefaults.colors(thumbColor = p.accent, activeTrackColor = p.accent)
                        )
                    }
                    else -> Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Add Your First Exam Target", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = p.textPrimary, textAlign = TextAlign.Center)
                        Text("Optional — you can skip and add exams anytime in Calendar.", fontSize = 12.sp, color = p.textMuted, textAlign = TextAlign.Center)
                        OutlinedTextField(
                            value = examTitle,
                            onValueChange = { examTitle = it },
                            label = { Text("Exam or Milestone Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = p.accent, unfocusedBorderColor = p.border,
                                focusedTextColor = p.textPrimary, unfocusedTextColor = p.textPrimary
                            )
                        )
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("In $daysAhead days ($targetExamIso)", fontSize = 12.sp, color = p.textPrimary, fontWeight = FontWeight.SemiBold)
                            Text("${daysBetweenIso(todayIso, targetExamIso)}d left", fontSize = 12.sp, color = p.accent, fontWeight = FontWeight.Bold)
                        }
                        Slider(
                            value = daysAhead.toFloat(),
                            onValueChange = { daysAhead = it.toInt() },
                            valueRange = 3f..180f,
                            colors = SliderDefaults.colors(thumbColor = p.accent, activeTrackColor = p.accent)
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ExamImportance.entries.forEach { imp ->
                                val act = importance == imp
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (act) Color(imp.colorHex).copy(alpha = 0.25f) else p.cardAlt)
                                        .border(1.dp, if (act) Color(imp.colorHex) else p.border, RoundedCornerShape(10.dp))
                                        .clickable { importance = imp }
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(imp.label, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = if (act) Color(imp.colorHex) else p.textMuted)
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (step > 0) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(p.cardAlt)
                            .border(1.dp, p.border, RoundedCornerShape(50))
                            .clickable { step-- }
                            .padding(horizontal = 20.dp, vertical = 14.dp)
                    ) {
                        Text("Back", color = p.textPrimary, fontWeight = FontWeight.SemiBold)
                    }
                }
                CornerSpreadPill(
                    onClick = {
                        if (step < 2) {
                            step++
                            if (step == 2) showConfetti = true
                        } else {
                            onComplete(goalMinutes, examTitle.takeIf { it.isNotBlank() }, targetExamIso, importance)
                        }
                    },
                    showSheen = true,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (step < 2) "Next" else "Let's Focus!", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

/** Session Complete celebration bottom sheet with animated ring, check tick, confetti, and stat chips. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SessionCompleteSheet(
    minutes: Int,
    mode: TimerMode,
    streak: Int,
    todayMinutes: Int,
    onDismiss: () -> Unit,
    onStartAnother: () -> Unit
) {
    val p = LocalStudyPalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val ring = remember { Animatable(0f) }
    LaunchedEffect(Unit) { ring.animateTo(1f, tween(900)) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = if (p.isDark) Color(0xF50B1325) else Color(0xFAFFFFFF)
    ) {
        Box(modifier = Modifier.fillMaxWidth().height(340.dp)) {
            ConfettiBurstCanvas()
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 22.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(modifier = Modifier.size(94.dp), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCircle(p.textMuted.copy(alpha = 0.2f), style = Stroke(width = 6.dp.toPx()))
                        drawArc(
                            brush = Brush.sweepGradient(listOf(p.accent, p.accent2, p.accent)),
                            startAngle = -90f,
                            sweepAngle = 360f * ring.value,
                            useCenter = false,
                            style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                    Icon(Icons.Rounded.Check, null, tint = p.accent, modifier = Modifier.size(44.dp))
                }
                Text(
                    text = if (mode == TimerMode.BREAK) "Break Complete!" else "Session Complete!",
                    fontSize = 23.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = p.textPrimary
                )
                Text(
                    text = if (mode == TimerMode.BREAK) "Refreshed and ready for your next block." else "Brilliant focus. Your streak and XP are updated!",
                    fontSize = 13.sp,
                    color = p.textMuted,
                    textAlign = TextAlign.Center
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatChip("${minutes}m", "Session", p.accent, Modifier.weight(1f))
                    StatChip("${streak}d", "Streak", Color(0xFFF97316), Modifier.weight(1f))
                    StatChip(formatHoursMins(todayMinutes), "Today", p.accent2, Modifier.weight(1f))
                }
                Spacer(Modifier.height(4.dp))
                CornerSpreadPill(
                    onClick = onStartAnother,
                    showSheen = true,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Start new session", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
            }
        }
    }
}

@Composable
private fun StatChip(value: String, label: String, color: Color, modifier: Modifier = Modifier) {
    val p = LocalStudyPalette.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(color.copy(alpha = 0.14f))
            .border(1.dp, color.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = color)
        Text(label, fontSize = 10.sp, color = p.textMuted)
    }
}

/** Streak Rescue banner card when user missed 1-2 days on a 3+ day streak. */
@Composable
fun StreakRescueBanner(
    info: StreakRescueInfo,
    spendableXp: Int,
    onRescue: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalStudyPalette.current
    val canAfford = spendableXp >= info.costXp
    GlassCard(
        modifier = modifier.fillMaxWidth(),
        borderColor = Color(0xFFF97316).copy(alpha = 0.55f),
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Save your ${info.priorStreak}-day streak!", fontWeight = FontWeight.Bold, color = Color(0xFFFB923C), fontSize = 14.sp)
                Text("Missed ${info.missedDays} day(s). Spend ${info.costXp} XP to restore it.", color = p.textMuted, fontSize = 11.5.sp)
            }
            Spacer(Modifier.width(8.dp))
            CornerSpreadPill(
                onClick = onRescue,
                enabled = canAfford,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp)
            ) {
                Text(if (canAfford) "Rescue (${info.costXp})" else "Need XP", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/** Liquid-glass Focus Task Picker bottom sheet with Free Focus, pending tasks, and Quick Add form. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FocusTaskPickerSheet(
    state: StudyFlowState,
    onSelectTask: (String?) -> Unit,
    onQuickAddTask: (title: String, minutes: Int, subjectId: String?) -> Unit,
    onDismiss: () -> Unit
) {
    val p = LocalStudyPalette.current
    var showAddForm by remember { mutableStateOf(false) }
    var newTitle by remember { mutableStateOf("") }
    var newMins by remember { mutableStateOf("25") }
    var newSubjectId by remember { mutableStateOf(state.activeSubjectId) }
    val pending = remember(state.tasks) { state.tasks.filter { !it.completed } }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = if (p.isDark) Color(0xEE0B1325) else Color(0xFAFFFFFF)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Select Focus Task", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = p.textPrimary)
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(p.accent.copy(alpha = 0.16f))
                        .clickable { showAddForm = !showAddForm }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Rounded.Add, null, tint = p.accent, modifier = Modifier.size(16.dp))
                    Text("Quick Add", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = p.accent)
                }
            }

            if (showAddForm) {
                GlassCard(contentPadding = PaddingValues(12.dp)) {
                    Text("Quick Add New Task", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = p.accent)
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(
                        value = newTitle, onValueChange = { newTitle = it },
                        label = { Text("Task title") }, singleLine = true, modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = newMins, onValueChange = { newMins = it.filter(Char::isDigit).take(3) },
                            label = { Text("Min") }, singleLine = true, modifier = Modifier.width(90.dp)
                        )
                        CornerSpreadPill(
                            onClick = {
                                if (newTitle.isNotBlank()) {
                                    onQuickAddTask(newTitle, newMins.toIntOrNull() ?: 25, newSubjectId)
                                    onDismiss()
                                }
                            },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 12.dp)
                        ) {
                            Text("Add & Focus", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Free Focus option
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (state.activeTaskId == null) p.accent.copy(alpha = 0.20f) else p.cardAlt)
                    .border(1.dp, if (state.activeTaskId == null) p.accent else p.border, RoundedCornerShape(14.dp))
                    .clickable { onSelectTask(null); onDismiss() }
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Free Focus", fontWeight = FontWeight.Bold, color = p.textPrimary)
                    Text("Timer without a linked task", fontSize = 11.sp, color = p.textMuted)
                }
                if (state.activeTaskId == null) Icon(Icons.Rounded.Check, null, tint = p.accent)
            }

            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 260.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(pending, key = { it.id }) { task ->
                    val subj = state.subjects.firstOrNull { it.id == task.subjectId }
                    val selected = state.activeTaskId == task.id
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) p.accent.copy(alpha = 0.20f) else p.cardAlt)
                            .border(1.dp, if (selected) p.accent else p.border, RoundedCornerShape(14.dp))
                            .clickable { onSelectTask(task.id); onDismiss() }
                            .padding(13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                            Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(Color(subj?.colorHex ?: 0xFF14B8A6)))
                            Column {
                                Text(task.title, fontWeight = FontWeight.SemiBold, color = p.textPrimary, fontSize = 13.5.sp)
                                Text("${task.targetMinutes}m target${if (subj != null) " · ${subj.name}" else ""}", fontSize = 11.sp, color = p.textMuted)
                            }
                        }
                        if (selected) Icon(Icons.Rounded.Check, null, tint = p.accent)
                    }
                }
                if (pending.isEmpty()) {
                    item {
                        Text(
                            "No pending tasks yet. Tap Quick Add above to create one!",
                            color = p.textMuted, fontSize = 12.sp, modifier = Modifier.padding(vertical = 12.dp)
                        )
                    }
                }
            }
        }
    }
}

/** Focus Audio & Chimes modal: 6 ambient sounds + volume slider + 5 chimes with preview. */
@Composable
fun FocusAudioModal(
    state: StudyFlowState,
    onSelectAmbient: (AmbientSound) -> Unit,
    onChangeVolume: (Float) -> Unit,
    onSelectChime: (ChimeSound) -> Unit,
    onUnlockSound: (AmbientSound) -> Unit,
    onDismiss: () -> Unit
) {
    val p = LocalStudyPalette.current
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        GlassCard(modifier = Modifier.fillMaxWidth(0.92f), contentPadding = PaddingValues(18.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.MusicNote, null, tint = p.accent)
                    Text("Focus Audio & Chimes", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = p.textPrimary)
                }
                IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, null, tint = p.textMuted) }
            }

            Text("Ambient Soundscape", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = p.textMuted)
            Spacer(Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                AmbientSound.entries.chunked(2).forEach { pair ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        pair.forEach { snd ->
                            val unlocked = snd.xpPrice == 0 || state.isUnlocked("sound:${snd.id}")
                            val sel = state.ambientSound == snd
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (sel) p.accent.copy(alpha = 0.22f) else p.cardAlt)
                                    .border(1.dp, if (sel) p.accent else p.border, RoundedCornerShape(12.dp))
                                    .clickable {
                                        if (unlocked) onSelectAmbient(snd) else onUnlockSound(snd)
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(snd.label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = if (sel) p.accent else p.textPrimary)
                                if (!unlocked) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.Lock, null, tint = Color(0xFFF59E0B), modifier = Modifier.size(12.dp))
                                        Text("${snd.xpPrice}", fontSize = 9.sp, color = Color(0xFFF59E0B), fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.VolumeUp, null, tint = p.accent, modifier = Modifier.size(18.dp))
                Slider(
                    value = state.ambientVolume,
                    onValueChange = onChangeVolume,
                    modifier = Modifier.weight(1f),
                    colors = SliderDefaults.colors(thumbColor = p.accent, activeTrackColor = p.accent)
                )
                Text("${(state.ambientVolume * 100).toInt()}%", fontSize = 11.sp, color = p.textMuted)
            }

            Spacer(Modifier.height(10.dp))
            Text("Session-End Chime (tap to preview)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = p.textMuted)
            Spacer(Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ChimeSound.entries.forEach { chime ->
                    val sel = state.chimeSound == chime
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (sel) p.accent.copy(alpha = 0.20f) else p.cardAlt)
                            .border(1.dp, if (sel) p.accent else p.border, RoundedCornerShape(12.dp))
                            .clickable {
                                onSelectChime(chime)
                                SoundEngine.playChime(chime)
                            }
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.NotificationsActive, null, tint = if (sel) p.accent else p.textMuted, modifier = Modifier.size(15.dp))
                            Text(chime.label, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = p.textPrimary)
                        }
                        if (sel) Icon(Icons.Rounded.Check, null, tint = p.accent, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

/** Custom Subject Color Picker Modal (16 swatches + hue slider). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SubjectColorModal(
    title: String,
    initialName: String = "",
    initialColor: Long = 0xFF14B8A6,
    onSave: (String, Long) -> Unit,
    onDismiss: () -> Unit
) {
    val p = LocalStudyPalette.current
    var name by remember { mutableStateOf(initialName) }
    var chosenColor by remember { mutableStateOf(initialColor) }
    var hue by remember { mutableFloatStateOf(175f) }

    Dialog(onDismissRequest = onDismiss) {
        GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(18.dp)) {
            Text(title, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = p.textPrimary)
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Subject Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color(chosenColor), unfocusedBorderColor = p.border,
                    focusedTextColor = p.textPrimary, unfocusedTextColor = p.textPrimary
                )
            )
            Spacer(Modifier.height(12.dp))
            Text("Pick Color", fontSize = 12.sp, color = p.textMuted, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SUBJECT_COLOR_SWATCHES.forEach { hex ->
                    val sel = chosenColor == hex
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(Color(hex))
                            .border(if (sel) 2.5.dp else 1.dp, if (sel) Color.White else Color.Transparent, CircleShape)
                            .clickable { chosenColor = hex }
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Text("Custom Hue", fontSize = 11.sp, color = p.textMuted)
            Slider(
                value = hue,
                onValueChange = {
                    hue = it
                    val c = android.graphics.Color.HSVToColor(floatArrayOf(it, 0.78f, 0.94f))
                    chosenColor = (c.toLong() and 0xFFFFFFFFL) or 0xFF000000L
                },
                valueRange = 0f..360f,
                colors = SliderDefaults.colors(thumbColor = Color(chosenColor), activeTrackColor = Color(chosenColor))
            )
            Spacer(Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(p.cardAlt)
                        .clickable { onDismiss() }
                        .padding(horizontal = 18.dp, vertical = 12.dp)
                ) { Text("Cancel", color = p.textMuted) }
                CornerSpreadPill(
                    onClick = { if (name.isNotBlank()) { onSave(name.trim(), chosenColor); onDismiss() } },
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 12.dp)
                ) {
                    Text("Save", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

/** Break & Posture Check dialog triggered from Study Buddy. */
@Composable
fun BreakPostureDialog(onStartBreak: () -> Unit, onDismiss: () -> Unit) {
    val p = LocalStudyPalette.current
    Dialog(onDismissRequest = onDismiss) {
        GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.SelfImprovement, null, tint = p.accent, modifier = Modifier.size(26.dp))
                Text("Break & Posture Check", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = p.textPrimary)
            }
            Spacer(Modifier.height(10.dp))
            Text("• Drop your shoulders away from your ears\n• Look 20 feet away for 20 seconds\n• Take 3 slow deep breaths\n• Drink a sip of water", fontSize = 13.sp, color = p.textPrimary, lineHeight = 22.sp)
            Spacer(Modifier.height(16.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier.clip(RoundedCornerShape(50)).background(p.cardAlt).clickable { onDismiss() }.padding(horizontal = 18.dp, vertical = 12.dp)
                ) { Text("Later", color = p.textMuted) }
                CornerSpreadPill(onClick = { onDismiss(); onStartBreak() }, modifier = Modifier.weight(1f), contentPadding = PaddingValues(vertical = 12.dp)) {
                    Text("Start Break", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
