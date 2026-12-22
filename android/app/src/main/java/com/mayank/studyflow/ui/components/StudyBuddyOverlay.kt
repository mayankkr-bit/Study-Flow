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
import androidx.compose.ui.graphics.Brush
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
import com.mayank.studyflow.data.BuddyAccessory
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
        return BuddyTip("Session Done!", "Awesome work! Stretch your arms & sip water.")
    }
    if (mode == TimerMode.BREAK) {
        return BuddyTip("Break Coach", "Rest your eyes 20 ft away for 20s and hydrate.")
    }
    val soonestExam = state.exams
        .map { it to DateKeys.daysUntil(it.dateKey) }
        .filter { it.second in 0..14 }
        .minByOrNull { it.second }
    if (soonestExam != null) {
        val (exam, days) = soonestExam
        val label = if (days == 0) "today!" else "in ${days}d"
        return BuddyTip("Exam Alert", "${exam.title} is $label — lock in a focused block.")
    }
    val nextTask = state.tasks.firstOrNull { !it.completed }
    if (nextTask != null) {
        return BuddyTip("Study Next", "Try \"${nextTask.title}\" (${nextTask.targetMinutes}m).")
    }
    if (state.subjects.isNotEmpty()) {
        val today = state.todayKey()
        val minutesBySub = state.sessions
            .filter { it.dateKey == today && it.mode != TimerMode.BREAK }
            .groupBy { it.subjectId }
            .mapValues { (_, list) -> list.sumOf { it.minutes } }
        val least = state.subjects.minByOrNull { minutesBySub[it.id] ?: 0 }
        if (least != null) {
            return BuddyTip("Balance Tip", "${least.name} has ${minutesBySub[least.id] ?: 0}m today — give it a boost!")
        }
    }
    if (isRunning) {
        return BuddyTip("Focusing", "Dialed in! Keep your momentum going.")
    }
    return BuddyTip("Study Buddy", "Tap Start or pick a task — I'll track your goal ring!")
}

/**
 * Full glossy StudyFlow Robot Buddy avatar:
 * - Outer Daily Goal progress ring
 * - Rounded glossy robot head morphing with active theme accent & Buddy skin
 * - Glossy dark visor, pink cheek glows, live blinking / sleepy / happy golden eyes
 * - Level evolution: Lv 2+ antenna, Lv 4+ star badge, Lv 6+ halo aura
 * - 60m+ red focus headband, 7-day streak sparkles
 * - XP Shop accessories: Headphones, Glasses, Grad Cap, Crown
 */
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

    val anim = rememberInfiniteTransition(label = "robotBuddy")
    val blinkPhase by anim.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(3400, easing = LinearEasing), RepeatMode.Restart),
        label = "blink"
    )
    val orbitPhase by anim.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
        label = "orbit"
    )
    val bob by anim.animateFloat(
        initialValue = -2f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Reverse),
        label = "bob"
    )

    val tip = remember(state.exams, state.tasks, state.subjects, state.sessions, mode, isRunning, justCompleted) {
        buildSmartSuggestion(state, mode, isRunning, justCompleted)
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val maxW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val maxH = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val buddySizePx = with(density) { 68.dp.toPx() }

        var offsetX by remember(maxW, state.buddyXFraction) {
            mutableFloatStateOf((state.buddyXFraction * maxW).coerceIn(8f, (maxW - buddySizePx - 8f).coerceAtLeast(8f)))
        }
        var offsetY by remember(maxH, state.buddyYFraction) {
            mutableFloatStateOf((state.buddyYFraction * maxH).coerceIn(72f, (maxH - buddySizePx - 140f).coerceAtLeast(72f)))
        }

        val dailyFraction = (state.todayMinutes.toFloat() / state.dailyGoalMinutes.coerceAtLeast(1).toFloat())
            .coerceIn(0f, 1f)
        val hasAntenna = state.level >= 2
        val hasStarBadge = state.level >= 4
        val hasHalo = state.level >= 6
        val hasHeadband = state.todayMinutes >= 60
        val hasStreakSparkles = state.currentStreak >= 7
        val showOnLeft = offsetX > maxW * 0.45f

        Box(
            modifier = Modifier.offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
        ) {
            AnimatedVisibility(
                visible = showBubble,
                enter = fadeIn(tween(150)) + scaleIn(spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium)),
                exit = fadeOut(tween(120)) + scaleOut(tween(120)),
                modifier = Modifier
                    .align(if (showOnLeft) Alignment.BottomEnd else Alignment.BottomStart)
                    .offset(x = if (showOnLeft) (-72).dp else 72.dp, y = (-8).dp)
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(min = 164.dp, max = 224.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.surface)
                        .border(1.dp, colors.accent.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                        .clickable { showBubble = false }
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(tip.tag, color = colors.accent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Text("  •  Lv ${state.level}", color = colors.textMuted, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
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

            Box(
                modifier = Modifier
                    .size(68.dp)
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragEnd = {
                                onPositionChanged(
                                    (offsetX / maxW).coerceIn(0.02f, 0.85f),
                                    (offsetY / maxH).coerceIn(0.06f, 0.80f)
                                )
                            },
                            onDrag = { change, drag ->
                                change.consume()
                                offsetX = (offsetX + drag.x).coerceIn(6f, (maxW - buddySizePx - 6f).coerceAtLeast(6f))
                                offsetY = (offsetY + drag.y).coerceIn(50f, (maxH - buddySizePx - 120f).coerceAtLeast(50f))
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
                    val cy = size.height / 2f + bob
                    val ringR = (size.minDimension / 2f) - 5.dp.toPx()

                    // Lv 6+ Halo Aura
                    if (hasHalo) {
                        drawOval(
                            color = Color(0xFFFDE047),
                            topLeft = Offset(cx - 14.dp.toPx(), cy - ringR + 2.dp.toPx()),
                            size = Size(28.dp.toPx(), 6.dp.toPx()),
                            style = Stroke(width = 2.dp.toPx())
                        )
                    }

                    // Translucent backing circle
                    drawCircle(color = Color(0xE80A101E), radius = ringR, center = Offset(cx, size.height / 2f))

                    // Outer Daily Goal Progress Ring
                    drawCircle(
                        color = Color(0x2DFFFFFF),
                        radius = ringR,
                        center = Offset(cx, size.height / 2f),
                        style = Stroke(width = 3.2.dp.toPx())
                    )
                    if (dailyFraction > 0.01f) {
                        drawArc(
                            brush = Brush.sweepGradient(listOf(colors.accent, colors.accentSecondary, colors.accent)),
                            startAngle = -90f,
                            sweepAngle = dailyFraction * 360f,
                            useCenter = false,
                            topLeft = Offset(cx - ringR, size.height / 2f - ringR),
                            size = Size(ringR * 2f, ringR * 2f),
                            style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }

                    val headW = 36.dp.toPx()
                    val headH = 29.dp.toPx()
                    val headLeft = cx - headW / 2f
                    val headTop = cy - headH / 2f + 2.dp.toPx()

                    // Lv 2+ Antenna
                    if (hasAntenna) {
                        drawLine(
                            color = Color(0xFFE2E8F0),
                            start = Offset(cx, headTop),
                            end = Offset(cx, headTop - 8.dp.toPx()),
                            strokeWidth = 2.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        drawCircle(
                            color = colors.accent,
                            radius = 3.dp.toPx(),
                            center = Offset(cx, headTop - 9.dp.toPx())
                        )
                    }

                    // Headphones accessory
                    if (state.buddyAccessory == BuddyAccessory.HEADPHONES) {
                        drawArc(
                            color = Color(0xFFF43F5E),
                            startAngle = 180f,
                            sweepAngle = 180f,
                            useCenter = false,
                            topLeft = Offset(headLeft - 3.dp.toPx(), headTop - 5.dp.toPx()),
                            size = Size(headW + 6.dp.toPx(), headH),
                            style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round)
                        )
                        drawRoundRect(
                            color = Color(0xFFF43F5E),
                            topLeft = Offset(headLeft - 5.dp.toPx(), headTop + 7.dp.toPx()),
                            size = Size(6.dp.toPx(), 13.dp.toPx()),
                            cornerRadius = CornerRadius(4f, 4f)
                        )
                        drawRoundRect(
                            color = Color(0xFFF43F5E),
                            topLeft = Offset(headLeft + headW - 1.dp.toPx(), headTop + 7.dp.toPx()),
                            size = Size(6.dp.toPx(), 13.dp.toPx()),
                            cornerRadius = CornerRadius(4f, 4f)
                        )
                    }

                    // Robot Head Chassis (blends skin color + active theme accent)
                    val shellBrush = Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.94f),
                            state.buddySkin.bodyColor.copy(alpha = 0.92f),
                            colors.accent.copy(alpha = 0.86f)
                        ),
                        startY = headTop,
                        endY = headTop + headH
                    )
                    drawRoundRect(
                        brush = shellBrush,
                        topLeft = Offset(headLeft, headTop),
                        size = Size(headW, headH),
                        cornerRadius = CornerRadius(11.dp.toPx(), 11.dp.toPx())
                    )

                    // Glossy Dark Visor Screen
                    val visorPadX = 4.dp.toPx()
                    val visorPadY = 5.dp.toPx()
                    val visorTop = headTop + visorPadY
                    val visorH = headH - visorPadY * 2f
                    val visorW = headW - visorPadX * 2f
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(Color(0xFF0A0F1D), Color(0xFF172033))),
                        topLeft = Offset(headLeft + visorPadX, visorTop),
                        size = Size(visorW, visorH),
                        cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx())
                    )

                    // Subtle diagonal glass highlight across visor
                    drawLine(
                        color = Color.White.copy(alpha = 0.16f),
                        start = Offset(headLeft + visorPadX + 3.dp.toPx(), visorTop + 2.dp.toPx()),
                        end = Offset(headLeft + visorPadX + 10.dp.toPx(), visorTop + 2.dp.toPx()),
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round
                    )

                    // Pink cheek glows inside visor
                    val cheekY = visorTop + visorH * 0.72f
                    drawCircle(
                        color = state.buddySkin.cheekColor.copy(alpha = 0.55f),
                        radius = 2.6.dp.toPx(),
                        center = Offset(cx - 8.5.dp.toPx(), cheekY)
                    )
                    drawCircle(
                        color = state.buddySkin.cheekColor.copy(alpha = 0.55f),
                        radius = 2.6.dp.toPx(),
                        center = Offset(cx + 8.5.dp.toPx(), cheekY)
                    )

                    // Expressive glowing eyes inside dark visor
                    val eyeY = visorTop + visorH * 0.48f
                    val eyeDx = 6.2.dp.toPx()
                    val isBlinking = blinkPhase > 0.94f && !isPaused
                    val eyeColor = when {
                        justCompleted -> Color(0xFFFDE047)
                        isPaused -> Color(0xFF94A3B8)
                        else -> colors.accentSecondary
                    }
                    when {
                        justCompleted -> {
                            listOf(-eyeDx, eyeDx).forEach { dx ->
                                val arc = Path().apply {
                                    moveTo(cx + dx - 3.6.dp.toPx(), eyeY + 1.dp.toPx())
                                    quadraticTo(cx + dx, eyeY - 4.2.dp.toPx(), cx + dx + 3.6.dp.toPx(), eyeY + 1.dp.toPx())
                                }
                                drawPath(arc, eyeColor, style = Stroke(2.3.dp.toPx(), cap = StrokeCap.Round))
                            }
                        }
                        isPaused -> {
                            listOf(-eyeDx, eyeDx).forEach { dx ->
                                val arc = Path().apply {
                                    moveTo(cx + dx - 3.4.dp.toPx(), eyeY)
                                    quadraticTo(cx + dx, eyeY + 3.2.dp.toPx(), cx + dx + 3.4.dp.toPx(), eyeY)
                                }
                                drawPath(arc, eyeColor, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
                            }
                        }
                        isBlinking -> {
                            listOf(-eyeDx, eyeDx).forEach { dx ->
                                drawLine(
                                    color = eyeColor,
                                    start = Offset(cx + dx - 3.4.dp.toPx(), eyeY),
                                    end = Offset(cx + dx + 3.4.dp.toPx(), eyeY),
                                    strokeWidth = 2.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                            }
                        }
                        else -> {
                            listOf(-eyeDx, eyeDx).forEach { dx ->
                                drawRoundRect(
                                    color = eyeColor,
                                    topLeft = Offset(cx + dx - 2.8.dp.toPx(), eyeY - 3.4.dp.toPx()),
                                    size = Size(5.6.dp.toPx(), 6.8.dp.toPx()),
                                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                                )
                                drawCircle(
                                    color = Color.White,
                                    radius = 1.dp.toPx(),
                                    center = Offset(cx + dx - 0.8.dp.toPx(), eyeY - 1.4.dp.toPx())
                                )
                            }
                        }
                    }

                    // Glasses accessory
                    if (state.buddyAccessory == BuddyAccessory.GLASSES) {
                        drawRoundRect(
                            color = Color(0xFFE2E8F0),
                            topLeft = Offset(cx - 11.dp.toPx(), eyeY - 4.5.dp.toPx()),
                            size = Size(9.5.dp.toPx(), 9.dp.toPx()),
                            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                            style = Stroke(width = 1.4.dp.toPx())
                        )
                        drawRoundRect(
                            color = Color(0xFFE2E8F0),
                            topLeft = Offset(cx + 1.5.dp.toPx(), eyeY - 4.5.dp.toPx()),
                            size = Size(9.5.dp.toPx(), 9.dp.toPx()),
                            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                            style = Stroke(width = 1.4.dp.toPx())
                        )
                        drawLine(
                            color = Color(0xFFE2E8F0),
                            start = Offset(cx - 1.5.dp.toPx(), eyeY),
                            end = Offset(cx + 1.5.dp.toPx(), eyeY),
                            strokeWidth = 1.4.dp.toPx()
                        )
                    }

                    // 60m+ session red focus headband
                    if (hasHeadband) {
                        drawRoundRect(
                            color = Color(0xFFDE082C),
                            topLeft = Offset(headLeft - 1.dp.toPx(), headTop + 1.dp.toPx()),
                            size = Size(headW + 2.dp.toPx(), 4.dp.toPx()),
                            cornerRadius = CornerRadius(4f, 4f)
                        )
                    }

                    // Grad Cap accessory
                    if (state.buddyAccessory == BuddyAccessory.GRAD_CAP) {
                        val capPath = Path().apply {
                            moveTo(cx, headTop - 9.dp.toPx())
                            lineTo(cx + 16.dp.toPx(), headTop - 3.dp.toPx())
                            lineTo(cx, headTop + 2.dp.toPx())
                            lineTo(cx - 16.dp.toPx(), headTop - 3.dp.toPx())
                            close()
                        }
                        drawPath(capPath, Color(0xFF1E293B))
                        drawPath(capPath, Color(0xFFFDE047), style = Stroke(1.dp.toPx()))
                    }

                    // Crown accessory
                    if (state.buddyAccessory == BuddyAccessory.CROWN) {
                        val crown = Path().apply {
                            moveTo(cx - 11.dp.toPx(), headTop + 1.dp.toPx())
                            lineTo(cx - 9.dp.toPx(), headTop - 9.dp.toPx())
                            lineTo(cx - 3.dp.toPx(), headTop - 3.dp.toPx())
                            lineTo(cx, headTop - 11.dp.toPx())
                            lineTo(cx + 3.dp.toPx(), headTop - 3.dp.toPx())
                            lineTo(cx + 9.dp.toPx(), headTop - 9.dp.toPx())
                            lineTo(cx + 11.dp.toPx(), headTop + 1.dp.toPx())
                            close()
                        }
                        drawPath(crown, Color(0xFFFBBF24))
                    }

                    // Lv 4+ Star Badge
                    if (hasStarBadge) {
                        drawCircle(
                            color = Color(0xFFFDE047),
                            radius = 4.dp.toPx(),
                            center = Offset(headLeft + headW - 2.dp.toPx(), headTop + 2.dp.toPx())
                        )
                    }

                    // 7-day Streak Sparkles orbiting the goal ring
                    if (hasStreakSparkles) {
                        for (i in 0 until 3) {
                            val angle = ((orbitPhase + i * 120f) * PI / 180.0)
                            val sx = cx + ((ringR + 1.5.dp.toPx()) * cos(angle)).toFloat()
                            val sy = size.height / 2f + ((ringR + 1.5.dp.toPx()) * sin(angle)).toFloat()
                            drawCircle(Color(0xFFFDE047), radius = 2.4.dp.toPx(), center = Offset(sx, sy))
                        }
                    }
                }
            }
        }
    }
}
