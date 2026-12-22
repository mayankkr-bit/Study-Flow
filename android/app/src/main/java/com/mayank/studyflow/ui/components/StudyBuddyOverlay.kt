package com.mayank.studyflow.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.draw.alpha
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
import com.mayank.studyflow.data.BuddySkin
import com.mayank.studyflow.data.StudyFlowState
import com.mayank.studyflow.data.daysBetweenIso
import com.mayank.studyflow.ui.theme.LocalStudyPalette
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

enum class BuddyMood { FOCUS, PAUSED, COMPLETED, CONCERNED }

/**
 * Floating draggable Study Buddy robot with:
 * - Edge-snapping on drag release + subtle fade while scrolling
 * - Daily goal ring, glossy visor morphing to accent, pink cheeks, blinking glowing eyes
 * - Level evolutions: Lv2+ antenna, Lv4+ star, Lv6+ halo
 * - Live reactions: 60m+ red headband, 7d+ streak sparkles
 * - 4 XP Shop skins: headphones, glasses, gradcap, aura
 * - Smart speech bubble with Study Next, Balance Tip, Exam Alert, Break Coach, Break & Posture Check
 */
@Composable
fun StudyBuddyOverlay(
    state: StudyFlowState,
    mood: BuddyMood,
    isScrolling: Boolean,
    onSavePosition: (Float, Float) -> Unit,
    onTriggerBreakCoach: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!state.buddyEnabled) return
    val p = LocalStudyPalette.current
    val density = LocalDensity.current

    var showBubble by remember { mutableStateOf(false) }
    var tipIndex by remember { mutableStateOf(0) }
    var isDragging by remember { mutableStateOf(false) }

    val targetAlpha = if (isScrolling && !isDragging && !showBubble) 0.40f else 1f
    val alpha by animateFloatAsState(targetAlpha, tween(260), label = "buddyFade")

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val maxW = with(density) { maxWidth.toPx() }
        val maxH = with(density) { maxHeight.toPx() }
        val buddyPx = with(density) { 64.dp.toPx() }

        var normX by remember(state.buddyPosX) { mutableFloatStateOf(state.buddyPosX) }
        var normY by remember(state.buddyPosY) { mutableFloatStateOf(state.buddyPosY) }
        val animX by animateFloatAsState(
            targetValue = normX,
            animationSpec = if (isDragging) tween(0) else spring(dampingRatio = 0.72f, stiffness = 360f),
            label = "snapX"
        )
        val animY by animateFloatAsState(
            targetValue = normY,
            animationSpec = if (isDragging) tween(0) else spring(dampingRatio = 0.78f, stiffness = 360f),
            label = "snapY"
        )

        val xPx = (animX * (maxW - buddyPx)).coerceIn(8f, (maxW - buddyPx - 8f).coerceAtLeast(8f))
        val yPx = (animY * (maxH - buddyPx)).coerceIn(80f, (maxH - buddyPx - 96f).coerceAtLeast(80f))
        val onRightSide = animX > 0.5f

        val smartTips = remember(state.todayMinutes, state.currentStreak, state.exams.size, state.tasks.size, tipIndex) {
            buildList {
                val pending = state.tasks.firstOrNull { !it.completed }
                if (pending != null) add("Study Next" to "Focus on \"${pending.title}\" (${pending.targetMinutes}m) next!")
                val nextExam = state.exams.sortedBy { it.dateIso }.firstOrNull { daysBetweenIso(state.todayIso, it.dateIso) >= 0 }
                if (nextExam != null) {
                    val d = daysBetweenIso(state.todayIso, nextExam.dateIso)
                    add("Exam Alert" to "${nextExam.title} is in ${if (d == 0) "today!" else "$d days."} Stay steady.")
                }
                if (state.todayMinutes >= 60) {
                    add("Break Coach" to "You hit ${state.todayMinutes}m today! Unclench your jaw and hydrate.")
                }
                val subjectCount = state.subjects.size
                if (subjectCount >= 2) {
                    add("Balance Tip" to "Rotate across your $subjectCount subjects for deeper recall.")
                }
                add("Study Next" to "Short 25m sprints keep consistency effortless. Ready?")
            }
        }
        val activeTip = smartTips[tipIndex % smartTips.size]

        // Speech Bubble
        AnimatedVisibility(
            visible = showBubble,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(150)),
            modifier = Modifier.offset {
                val bx = if (onRightSide) (xPx - with(density) { 216.dp.toPx() }).coerceAtLeast(16f) else xPx + buddyPx + 8f
                val by = (yPx - with(density) { 54.dp.toPx() }).coerceIn(90f, maxH - with(density) { 180.dp.toPx() })
                IntOffset(bx.roundToInt(), by.roundToInt())
            }
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 212.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (p.isDark) Color(0xF00F172A) else Color(0xF8FFFFFF))
                    .border(BorderStroke(1.dp, p.accent.copy(alpha = 0.50f)), RoundedCornerShape(16.dp))
                    .padding(11.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(activeTip.first.uppercase(), fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, color = p.accent, letterSpacing = 0.8.sp)
                    Text("· Lv ${state.level}", fontSize = 9.sp, color = p.textMuted)
                }
                Text(activeTip.second, fontSize = 11.5.sp, color = p.textPrimary, lineHeight = 15.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(p.accent.copy(alpha = 0.16f))
                            .clickable {
                                showBubble = false
                                onTriggerBreakCoach()
                            }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text("Break & Posture Check", fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold, color = p.accent)
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(p.textMuted.copy(alpha = 0.14f))
                            .clickable { tipIndex++ }
                            .padding(horizontal = 7.dp, vertical = 4.dp)
                    ) {
                        Text("Next", fontSize = 9.5.sp, color = p.textMuted)
                    }
                }
            }
        }

        // Draggable Floating Robot
        Box(
            modifier = Modifier
                .offset { IntOffset(xPx.roundToInt(), yPx.roundToInt()) }
                .size(64.dp)
                .alpha(alpha)
                .pointerInput(maxW, maxH) {
                    detectDragGestures(
                        onDragStart = { isDragging = true },
                        onDragEnd = {
                            isDragging = false
                            // Snap neatly to left or right edge
                            val snappedX = if (normX >= 0.5f) 0.94f else 0.06f
                            normX = snappedX
                            onSavePosition(snappedX, normY)
                        },
                        onDragCancel = { isDragging = false },
                        onDrag = { change, drag ->
                            change.consume()
                            val availW = (maxW - buddyPx).coerceAtLeast(1f)
                            val availH = (maxH - buddyPx).coerceAtLeast(1f)
                            normX = (normX + drag.x / availW).coerceIn(0.02f, 0.98f)
                            normY = (normY + drag.y / availH).coerceIn(0.10f, 0.88f)
                        }
                    )
                }
                .clickable {
                    if (state.soundEnabled) SoundEngine.playBuddyCheer()
                    if (showBubble) tipIndex++
                    showBubble = !showBubble
                },
            contentAlignment = Alignment.Center
        ) {
            StudyBuddyRobotCanvas(
                goalProgress = state.dailyGoalProgress,
                level = state.level,
                todayMinutes = state.todayMinutes,
                streak = state.currentStreak,
                skin = state.buddySkin,
                mood = mood,
                accent = p.accent,
                accent2 = p.accent2,
                modifier = Modifier.size(62.dp)
            )
        }
    }
}

@Composable
fun StudyBuddyRobotCanvas(
    goalProgress: Float,
    level: Int,
    todayMinutes: Int,
    streak: Int,
    skin: BuddySkin,
    mood: BuddyMood,
    accent: Color,
    accent2: Color,
    modifier: Modifier = Modifier
) {
    val tr = rememberInfiniteTransition(label = "buddyAnim")
    val pulse by tr.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Restart),
        label = "pulse"
    )
    val bob = sin(pulse * 2f * PI.toFloat()) * 2.5f
    val blink = (pulse in 0.48f..0.52f)

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f + bob

        // Radiant Aura Skin
        if (skin == BuddySkin.AURA) {
            drawCircle(
                brush = Brush.radialGradient(listOf(accent.copy(alpha = 0.45f), accent2.copy(alpha = 0.12f), Color.Transparent)),
                radius = w * 0.56f,
                center = Offset(cx, cy)
            )
        }

        // Daily Goal Progress Ring around Buddy
        drawCircle(
            color = Color.White.copy(alpha = 0.12f),
            radius = w * 0.44f,
            center = Offset(cx, h / 2f),
            style = Stroke(width = 2.6.dp.toPx())
        )
        drawArc(
            brush = Brush.sweepGradient(listOf(accent, accent2, accent)),
            startAngle = -90f,
            sweepAngle = goalProgress.coerceIn(0f, 1f) * 360f,
            useCenter = false,
            topLeft = Offset(cx - w * 0.44f, h / 2f - w * 0.44f),
            size = Size(w * 0.88f, w * 0.88f),
            style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round)
        )

        // Lv6+ Halo
        if (level >= 6) {
            drawOval(
                color = Color(0xFFFDE047),
                topLeft = Offset(cx - w * 0.20f, cy - h * 0.43f),
                size = Size(w * 0.40f, h * 0.10f),
                style = Stroke(width = 2.dp.toPx())
            )
        }

        // Lv2+ Antenna
        if (level >= 2) {
            drawLine(accent2, Offset(cx, cy - h * 0.24f), Offset(cx, cy - h * 0.36f), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
            drawCircle(Color(0xFFFDE047), radius = 3.dp.toPx(), center = Offset(cx, cy - h * 0.37f))
        }

        // Headphones skin
        if (skin == BuddySkin.HEADPHONES) {
            drawArc(
                color = Color(0xFF1E293B),
                startAngle = 190f, sweepAngle = 160f, useCenter = false,
                topLeft = Offset(cx - w * 0.30f, cy - h * 0.30f),
                size = Size(w * 0.60f, h * 0.48f),
                style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
            )
            drawRoundRect(accent, Offset(cx - w * 0.35f, cy - h * 0.09f), Size(w * 0.11f, h * 0.20f), CornerRadius(6f))
            drawRoundRect(accent, Offset(cx + w * 0.24f, cy - h * 0.09f), Size(w * 0.11f, h * 0.20f), CornerRadius(6f))
        }

        // Main Glossy Robot Head
        val headW = w * 0.56f
        val headH = h * 0.46f
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(accent.copy(alpha = 0.96f), accent2.copy(alpha = 0.90f))),
            topLeft = Offset(cx - headW / 2f, cy - headH / 2f),
            size = Size(headW, headH),
            cornerRadius = CornerRadius(headH * 0.42f, headH * 0.42f)
        )

        // 60m+ Focus Red Headband
        if (todayMinutes >= 60) {
            drawRoundRect(
                color = Color(0xFFEF4444),
                topLeft = Offset(cx - headW / 2f - 1f, cy - headH * 0.36f),
                size = Size(headW + 2f, h * 0.07f),
                cornerRadius = CornerRadius(4f)
            )
        }

        // Scholar Cap skin (`gradcap`)
        if (skin == BuddySkin.GRADCAP) {
            val cap = Path().apply {
                moveTo(cx, cy - h * 0.42f)
                lineTo(cx + w * 0.30f, cy - h * 0.28f)
                lineTo(cx, cy - h * 0.18f)
                lineTo(cx - w * 0.30f, cy - h * 0.28f)
                close()
            }
            drawPath(cap, Color(0xFF0F172A))
            drawLine(Color(0xFFFBBF24), Offset(cx + w * 0.24f, cy - h * 0.26f), Offset(cx + w * 0.26f, cy - h * 0.12f), strokeWidth = 2.dp.toPx())
        }

        // Dark Visor Screen
        val vW = headW * 0.78f
        val vH = headH * 0.58f
        drawRoundRect(
            color = Color(0xFF060B16),
            topLeft = Offset(cx - vW / 2f, cy - vH * 0.44f),
            size = Size(vW, vH),
            cornerRadius = CornerRadius(vH * 0.38f)
        )

        // Eyes by mood + blink
        val eyeY = cy - vH * 0.08f
        val eyeOff = vW * 0.24f
        val eyeCol = when (mood) {
            BuddyMood.CONCERNED -> Color(0xFFFBBF24)
            BuddyMood.COMPLETED -> Color(0xFF34D399)
            BuddyMood.PAUSED -> Color(0xFF93C5FD)
            BuddyMood.FOCUS -> Color(0xFF67E8F9)
        }
        if (blink && mood != BuddyMood.CONCERNED) {
            drawLine(eyeCol, Offset(cx - eyeOff - 4f, eyeY), Offset(cx - eyeOff + 4f, eyeY), strokeWidth = 2.2.dp.toPx(), cap = StrokeCap.Round)
            drawLine(eyeCol, Offset(cx + eyeOff - 4f, eyeY), Offset(cx + eyeOff + 4f, eyeY), strokeWidth = 2.2.dp.toPx(), cap = StrokeCap.Round)
        } else if (mood == BuddyMood.COMPLETED) {
            drawArc(eyeCol, 190f, 160f, false, Offset(cx - eyeOff - 5f, eyeY - 3f), Size(10f, 8f), style = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round))
            drawArc(eyeCol, 190f, 160f, false, Offset(cx + eyeOff - 5f, eyeY - 3f), Size(10f, 8f), style = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round))
        } else if (mood == BuddyMood.CONCERNED) {
            drawCircle(eyeCol, radius = 3.2.dp.toPx(), center = Offset(cx - eyeOff, eyeY))
            drawCircle(eyeCol, radius = 3.2.dp.toPx(), center = Offset(cx + eyeOff, eyeY))
            // Concerned mouth
            drawArc(
                color = Color(0xFFF87171),
                startAngle = 200f, sweepAngle = 140f, useCenter = false,
                topLeft = Offset(cx - 7.dp.toPx(), eyeY + 4.dp.toPx()),
                size = Size(14.dp.toPx(), 7.dp.toPx()),
                style = Stroke(1.8.dp.toPx(), cap = StrokeCap.Round)
            )
        } else {
            drawCircle(eyeCol, radius = 3.2.dp.toPx(), center = Offset(cx - eyeOff, eyeY))
            drawCircle(eyeCol, radius = 3.2.dp.toPx(), center = Offset(cx + eyeOff, eyeY))
        }

        // Glasses skin
        if (skin == BuddySkin.GLASSES) {
            drawCircle(Color(0xFFFDE047), radius = 6.dp.toPx(), center = Offset(cx - eyeOff, eyeY), style = Stroke(1.6.dp.toPx()))
            drawCircle(Color(0xFFFDE047), radius = 6.dp.toPx(), center = Offset(cx + eyeOff, eyeY), style = Stroke(1.6.dp.toPx()))
            drawLine(Color(0xFFFDE047), Offset(cx - eyeOff + 6.dp.toPx(), eyeY), Offset(cx + eyeOff - 6.dp.toPx(), eyeY), strokeWidth = 1.6.dp.toPx())
        }

        // Pink cheek glows
        drawCircle(Color(0xFFF472B6).copy(alpha = 0.55f), radius = 3.dp.toPx(), center = Offset(cx - vW * 0.36f, eyeY + 6.dp.toPx()))
        drawCircle(Color(0xFFF472B6).copy(alpha = 0.55f), radius = 3.dp.toPx(), center = Offset(cx + vW * 0.36f, eyeY + 6.dp.toPx()))

        // Lv4+ Star badge
        if (level >= 4) {
            drawCircle(Color(0xFFFACC15), radius = 3.4.dp.toPx(), center = Offset(cx + headW * 0.42f, cy - headH * 0.36f))
        }

        // 7d+ Streak Sparkles
        if (streak >= 7) {
            val sA = 0.4f + 0.6f * sin(pulse * 4f * PI.toFloat()).let { if (it < 0f) -it else it }
            drawCircle(Color(0xFFFDE047).copy(alpha = sA), radius = 2.4.dp.toPx(), center = Offset(w * 0.14f, h * 0.22f))
            drawCircle(Color(0xFF67E8F9).copy(alpha = sA), radius = 2.2.dp.toPx(), center = Offset(w * 0.86f, h * 0.20f))
        }
    }
}
