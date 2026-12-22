package com.mayank.studyflow.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mayank.studyflow.audio.SoundEngine
import com.mayank.studyflow.data.AppState
import com.mayank.studyflow.data.DateKeys
import com.mayank.studyflow.data.TimerMode
import com.mayank.studyflow.ui.theme.LocalStudyFlowColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private data class BuddyTip(val tag: String, val message: String)

private fun buildSmartSuggestion(
    state: AppState,
    mode: TimerMode,
    isRunning: Boolean,
    justCompleted: Boolean
): BuddyTip {
    if (justCompleted) {
        return BuddyTip("Nice Work!", "Session logged! Take a quick stretch & sip water.")
    }
    if (mode == TimerMode.BREAK) {
        return BuddyTip("Break Tip", "Look 20 ft away for 20s and relax your shoulders.")
    }
    // Exam Alert
    val soonestExam = state.exams
        .map { it to DateKeys.daysUntil(it.dateKey) }
        .filter { it.second in 0..14 }
        .minByOrNull { it.second }
    if (soonestExam != null) {
        val (exam, days) = soonestExam
        val label = if (days == 0) "today!" else "in ${days}d"
        return BuddyTip("Exam Alert", "${exam.title} is $label — lock in a focused block.")
    }
    // Study Next (pending task)
    val nextTask = state.tasks.firstOrNull { !it.completed }
    if (nextTask != null) {
        return BuddyTip("Study Next", "Try \"${nextTask.title}\" (${nextTask.targetMinutes}m).")
    }
    // Balance Tip (least studied subject today)
    if (state.subjects.isNotEmpty()) {
        val today = state.todayKey()
        val minutesBySub = state.sessions
            .filter { it.dateKey == today && it.mode != TimerMode.BREAK }
            .groupBy { it.subjectId }
            .mapValues { (_, list) -> list.sumOf { it.minutes } }
        val least = state.subjects.minByOrNull { minutesBySub[it.id] ?: 0 }
        if (least != null) {
            val mins = minutesBySub[least.id] ?: 0
            return BuddyTip("Balance Tip", "${least.name} has ${mins}m today — give it a boost!")
        }
    }
    if (isRunning) {
        return BuddyTip("Focusing", "Doing awesome! One calm minute at a time.")
    }
    return BuddyTip("Study Buddy", "Add a task or hit Start — I'll track your goal ring!")
}

@Composable
fun FloatingStudyBuddyOverlay(
    state: AppState,
    mode: TimerMode,
    isRunning: Boolean,
    isPaused: Boolean,
    justCompleted: Boolean,
    onPositionChanged: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    if (!state.buddyVisible) return
    val colors = LocalStudyFlowColors.current
    val density = LocalDensity.current

    var showBubble by remember { mutableStateOf(false) }

    val anim = rememberInfiniteTransition(label = "buddyAnim")
    val blinkPhase by anim.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(3400, easing = LinearEasing), RepeatMode.Restart),
        label = "blink"
    )
    val sparklePhase by anim.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
        label = "sparkle"
    )

    val tip = remember(state.exams, state.tasks, state.subjects, state.sessions, mode, isRunning, justCompleted) {
        buildSmartSuggestion(state, mode, isRunning, justCompleted)
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val maxW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val maxH = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val buddySizePx = with(density) { 58.dp.toPx() }

        var offsetX by remember(maxW, state.buddyXFraction) {
            mutableFloatStateOf((state.buddyXFraction * maxW).coerceIn(12f, (maxW - buddySizePx - 12f).coerceAtLeast(12f)))
        }
        var offsetY by remember(maxH, state.buddyYFraction) {
            mutableFloatStateOf((state.buddyYFraction * maxH).coerceIn(100f, (maxH - buddySizePx - 160f).coerceAtLeast(100f)))
        }

        val dailyFraction = (state.todayMinutes.toFloat() / state.dailyGoalMinutes.coerceAtLeast(1).toFloat())
            .coerceIn(0f, 1f)
        val hasHeadband = state.todayMinutes >= 60
        val hasStreakSparkles = state.currentStreak >= 7

        val showOnLeft = offsetX > maxW * 0.45f

        Box(
            modifier = Modifier.offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
        ) {
            // Smart speech bubble
            AnimatedVisibility(
                visible = showBubble,
                enter = fadeIn(tween(150)) + scaleIn(spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium)),
                exit = fadeOut(tween(120)) + scaleOut(tween(120)),
                modifier = Modifier
                    .align(if (showOnLeft) Alignment.BottomEnd else Alignment.BottomStart)
                    .offset(
                        x = if (showOnLeft) (-64).dp else 64.dp,
                        y = (-6).dp
                    )
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(min = 160.dp, max = 216.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.surface)
                        .border(1.dp, colors.accent.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                        .clickable { showBubble = false }
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = tip.tag,
                            color = colors.accent,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "  •  Lv ${state.level}",
                            color = colors.textMuted,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Text(
                        text = tip.message,
                        color = colors.textPrimary,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        modifier = Modifier.padding(top = 3.dp)
                    )
                }
            }

            // Draggable Buddy bubble + daily goal progress ring + expressive face
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragEnd = {
                                onPositionChanged(
                                    (offsetX / maxW).coerceIn(0.03f, 0.88f),
                                    (offsetY / maxH).coerceIn(0.08f, 0.82f)
                                )
                            },
                            onDrag = { change, drag ->
                                change.consume()
                                offsetX = (offsetX + drag.x).coerceIn(8f, (maxW - buddySizePx - 8f).coerceAtLeast(8f))
                                offsetY = (offsetY + drag.y).coerceIn(60f, (maxH - buddySizePx - 140f).coerceAtLeast(60f))
                            }
                        )
                    }
                    .clip(CircleShape)
                    .clickable {
                        showBubble = !showBubble
                        if (state.soundEnabled) SoundEngine.playBuddyCheer()
                    },
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val ringR = (size.minDimension / 2f) - 4.dp.toPx()

                    // Dark translucent base backing
                    drawCircle(color = Color(0xE8101624), radius = ringR)

                    // Goal progress track + arc
                    drawCircle(
                        color = Color(0x33FFFFFF),
                        radius = ringR,
                        style = Stroke(width = 3.2.dp.toPx())
                    )
                    if (dailyFraction > 0.01f) {
                        drawArc(
                            color = colors.accent,
                            startAngle = -90f,
                            sweepAngle = dailyFraction * 360f,
                            useCenter = false,
                            topLeft = Offset(cx - ringR, cy - ringR),
                            size = Size(ringR * 2f, ringR * 2f),
                            style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }

                    // Study Buddy body
                    val bodyR = ringR * 0.68f
                    drawCircle(color = state.buddySkin.bodyColor, radius = bodyR, center = Offset(cx, cy + 2f))

                    // 60m+ focus headband
                    if (hasHeadband) {
                        drawRoundRect(
                            color = Color(0xFFDE082C),
                            topLeft = Offset(cx - bodyR * 0.92f, cy - bodyR * 0.56f),
                            size = Size(bodyR * 1.84f, 4.5.dp.toPx()),
                            cornerRadius = CornerRadius(4f, 4f)
                        )
                    }

                    // Expressive cheeks
                    drawCircle(
                        color = state.buddySkin.cheekColor.copy(alpha = 0.55f),
                        radius = 3.2.dp.toPx(),
                        center = Offset(cx - bodyR * 0.45f, cy + bodyR * 0.25f)
                    )
                    drawCircle(
                        color = state.buddySkin.cheekColor.copy(alpha = 0.55f),
                        radius = 3.2.dp.toPx(),
                        center = Offset(cx + bodyR * 0.45f, cy + bodyR * 0.25f)
                    )

                    // Expressive eyes (sleepy when paused, blinking when focusing, happy on completion)
                    val eyeY = cy - bodyR * 0.05f
                    val eyeDx = bodyR * 0.34f
                    val isBlinking = blinkPhase > 0.94f && !isPaused
                    when {
                        justCompleted -> {
                            listOf(-eyeDx, eyeDx).forEach { dx ->
                                val arc = Path().apply {
                                    moveTo(cx + dx - 4.dp.toPx(), eyeY + 1.dp.toPx())
                                    quadraticTo(cx + dx, eyeY - 4.dp.toPx(), cx + dx + 4.dp.toPx(), eyeY + 1.dp.toPx())
                                }
                                drawPath(arc, Color(0xFF0B0B0F), style = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round))
                            }
                        }
                        isPaused || isBlinking -> {
                            listOf(-eyeDx, eyeDx).forEach { dx ->
                                drawLine(
                                    color = Color(0xFF0B0B0F),
                                    start = Offset(cx + dx - 3.6.dp.toPx(), eyeY),
                                    end = Offset(cx + dx + 3.6.dp.toPx(), eyeY),
                                    strokeWidth = 2.2.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                            }
                        }
                        else -> {
                            drawCircle(Color(0xFF0B0B0F), radius = 2.7.dp.toPx(), center = Offset(cx - eyeDx, eyeY))
                            drawCircle(Color(0xFF0B0B0F), radius = 2.7.dp.toPx(), center = Offset(cx + eyeDx, eyeY))
                            drawCircle(Color.White, radius = 1.dp.toPx(), center = Offset(cx - eyeDx - 1f, eyeY - 1f))
                            drawCircle(Color.White, radius = 1.dp.toPx(), center = Offset(cx + eyeDx - 1f, eyeY - 1f))
                        }
                    }

                    // Smile
                    val smilePath = Path().apply {
                        val mouthW = if (justCompleted) 6.dp.toPx() else 4.2.dp.toPx()
                        moveTo(cx - mouthW, cy + bodyR * 0.30f)
                        quadraticTo(
                            cx,
                            cy + bodyR * (if (justCompleted) 0.56f else if (isPaused) 0.25f else 0.44f),
                            cx + mouthW,
                            cy + bodyR * 0.30f
                        )
                    }
                    drawPath(smilePath, Color(0xFF0B0B0F), style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))

                    // 7-day streak sparkles orbiting Study Buddy
                    if (hasStreakSparkles) {
                        for (i in 0 until 3) {
                            val angle = ((sparklePhase + i * 120f) * PI / 180.0)
                            val sx = cx + ((ringR + 1.5.dp.toPx()) * cos(angle)).toFloat()
                            val sy = cy + ((ringR + 1.5.dp.toPx()) * sin(angle)).toFloat()
                            drawCircle(color = Color(0xFFFDE047), radius = 2.6.dp.toPx(), center = Offset(sx, sy))
                        }
                    }
                }
            }
        }
    }
}
