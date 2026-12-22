package com.mayank.studyflow.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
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
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mayank.studyflow.data.ClockFont
import com.mayank.studyflow.data.ClockStyle
import com.mayank.studyflow.data.TimerMode
import com.mayank.studyflow.data.TimerUiState
import com.mayank.studyflow.ui.theme.StudyFlowTheme
import com.mayank.studyflow.ui.theme.toClockTextStyle
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * 60–120fps native Compose Canvas timer dial supporting all 9 Clock Styles,
 * all 6 Clock Fonts, and circular touch-drag duration adjustment (1–180m Focus / 1–60m Break)
 * with light haptic ticks. Zero `Modifier.blur()` used anywhere.
 */
@Composable
fun InteractiveTimerDial(
    timer: TimerUiState,
    subjectName: String?,
    subjectColor: Color?,
    onDragDurationChange: (Int, Boolean) -> Unit,
    dialSize: Dp = 264.dp,
    isFullscreen: Boolean = false,
    modifier: Modifier = Modifier
) {
    val colors = StudyFlowTheme.colors
    val haptic = LocalHapticFeedback.current
    val canDrag = !isFullscreen && !timer.isRunning && !timer.isPaused && timer.mode != TimerMode.COUNT_UP
    val maxMinutes = when (timer.mode) {
        TimerMode.BREAK -> TimerUiState.MAX_BREAK_MINUTES
        TimerMode.FOCUS, TimerMode.COUNT_UP -> TimerUiState.MAX_FOCUS_MINUTES
    }
    val minMinutes = 1
    val latestCanDrag by rememberUpdatedState(canDrag)
    val latestMaxMinutes by rememberUpdatedState(maxMinutes)
    val latestOnChange by rememberUpdatedState(onDragDurationChange)

    var lastHapticMin by remember { mutableIntStateOf(timer.activeTargetMinutes) }

    // Shared continuous low-cost animation clock read STRICTLY inside Canvas draw scope
    val needsLoop = timer.isRunning ||
        timer.clockStyle == ClockStyle.LIQUID_WAVE ||
        timer.clockStyle == ClockStyle.PLANET_ORBIT ||
        timer.clockStyle == ClockStyle.BREATHING_PULSE ||
        timer.clockStyle == ClockStyle.HOURGLASS

    val infiniteTransition = rememberInfiniteTransition(label = "dialAnim")
    val animPhaseState = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4_400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "dialPhase"
    )
    val pulseState = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2_400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dialPulse"
    )

    // Angle representing either elapsed progress (running/paused/count-up) or selected duration (idle drag)
    val arcFraction = if (timer.isRunning || timer.isPaused || timer.mode == TimerMode.COUNT_UP) {
        timer.progress.coerceIn(0f, 1f)
    } else {
        (timer.activeTargetMinutes.toFloat() / maxMinutes.toFloat()).coerceIn(0.01f, 1f)
    }

    val accentA = subjectColor ?: colors.accentStart
    val accentB = when (timer.clockStyle) {
        ClockStyle.NEON_GLOW -> Color(0xFF22D3EE)
        ClockStyle.SUNRISE_ARC -> Color(0xFFFBBF24)
        ClockStyle.LIQUID_WAVE -> Color(0xFF38BDF8)
        ClockStyle.PLANET_ORBIT -> Color(0xFFA78BFA)
        else -> colors.accentEnd
    }

    val statusText = when {
        timer.isRunning && timer.mode == TimerMode.BREAK -> "Recharging..."
        timer.isRunning && timer.mode == TimerMode.COUNT_UP -> "Counting up · min 10m to log"
        timer.isRunning -> "Deep focus active"
        timer.isPaused -> "Paused"
        timer.mode == TimerMode.BREAK -> "Ready for a break"
        timer.mode == TimerMode.COUNT_UP -> "Open-ended focus"
        else -> "Drag ring to set minutes"
    }

    val dragModifier = Modifier
        .pointerInput(Unit) {
            detectDragGestures(
                onDragStart = { offset ->
                    if (!latestCanDrag) return@detectDragGestures
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val mins = offsetToMinutes(offset, cx, cy, minMinutes, latestMaxMinutes)
                    lastHapticMin = mins
                    latestOnChange(mins, false)
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                },
                onDragEnd = {
                    if (!latestCanDrag) return@detectDragGestures
                    latestOnChange(lastHapticMin, true)
                },
                onDragCancel = {
                    if (!latestCanDrag) return@detectDragGestures
                    latestOnChange(lastHapticMin, true)
                },
                onDrag = { change, _ ->
                    if (!latestCanDrag) return@detectDragGestures
                    change.consume()
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val mins = offsetToMinutes(change.position, cx, cy, minMinutes, latestMaxMinutes)
                    if (mins != lastHapticMin) {
                        lastHapticMin = mins
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        latestOnChange(mins, false)
                    }
                }
            )
        }
        .pointerInput(Unit) {
            detectTapGestures { offset ->
                if (!latestCanDrag) return@detectTapGestures
                val cx = size.width / 2f
                val cy = size.height / 2f
                val dx = offset.x - cx
                val dy = offset.y - cy
                val dist = kotlin.math.sqrt(dx * dx + dy * dy)
                val minDim = minOf(size.width, size.height).toFloat()
                val outer = minDim * 0.50f
                val inner = minDim * 0.30f
                if (dist in inner..outer) {
                    val mins = offsetToMinutes(offset, cx, cy, minMinutes, latestMaxMinutes)
                    lastHapticMin = mins
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    latestOnChange(mins, true)
                }
            }
        }

    Box(
        modifier = modifier
            .size(dialSize)
            .then(if (canDrag) dragModifier else Modifier),
        contentAlignment = Alignment.Center
    ) {
        if (timer.clockStyle == ClockStyle.FLIP_CLOCK) {
            FlipClockStyleView(
                timer = timer,
                accentA = accentA,
                accentB = accentB,
                arcFraction = arcFraction,
                statusText = statusText,
                subjectName = subjectName,
                isFullscreen = isFullscreen
            )
        } else {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val cx = w / 2f
                val cy = h / 2f
                val radius = size.minDimension * 0.43f
                val phase = if (needsLoop) animPhaseState.value else 0f
                val pulse = if (needsLoop) pulseState.value else 0.5f

                val trackStroke = 4.5.dp.toPx()
                val progressStroke = 3.5.dp.toPx()

                when (timer.clockStyle) {
                    ClockStyle.CLASSIC_RING -> {
                        drawClassicRing(
                            cx = cx,
                            cy = cy,
                            radius = radius,
                            arcFraction = arcFraction,
                            trackColor = if (colors.isDark) Color.White.copy(alpha = 0.10f) else Color(0xFF0F172A).copy(alpha = 0.10f),
                            accentA = accentA,
                            accentB = accentB,
                            trackStroke = trackStroke,
                            progressStroke = progressStroke,
                            showKnob = canDrag || timer.isRunning
                        )
                    }

                    ClockStyle.NEON_GLOW -> {
                        drawNeonGlowRing(
                            cx = cx,
                            cy = cy,
                            radius = radius,
                            arcFraction = arcFraction,
                            accentA = accentB,
                            accentB = accentA,
                            trackStroke = trackStroke,
                            pulse = pulse
                        )
                    }

                    ClockStyle.MINIMAL_DIAL -> {
                        drawMinimalRing(
                            cx = cx,
                            cy = cy,
                            radius = radius,
                            arcFraction = arcFraction,
                            trackColor = colors.cardBorder,
                            accent = accentA,
                            showKnob = canDrag
                        )
                    }

                    ClockStyle.HOURGLASS -> {
                        drawHourglassBackdrop(
                            cx = cx,
                            cy = cy,
                            radius = radius,
                            progress = arcFraction,
                            isRunning = timer.isRunning,
                            phase = phase,
                            trackColor = colors.cardBorder,
                            accentA = accentA,
                            accentB = accentB
                        )
                    }

                    ClockStyle.PLANET_ORBIT -> {
                        drawPlanetOrbit(
                            cx = cx,
                            cy = cy,
                            radius = radius,
                            arcFraction = arcFraction,
                            phase = phase,
                            trackColor = colors.cardBorder,
                            accentA = accentA,
                            accentB = accentB
                        )
                    }

                    ClockStyle.LIQUID_WAVE -> {
                        drawLiquidWave(
                            cx = cx,
                            cy = cy,
                            radius = radius,
                            fillFraction = if (timer.isRunning || timer.isPaused || timer.mode == TimerMode.COUNT_UP) {
                                (1f - arcFraction).coerceIn(0.06f, 0.94f)
                            } else {
                                arcFraction.coerceIn(0.10f, 0.92f)
                            },
                            phase = phase,
                            trackColor = colors.cardBorder,
                            waveA = accentB,
                            waveB = accentA
                        )
                    }

                    ClockStyle.SUNRISE_ARC -> {
                        drawSunriseArc(
                            cx = cx,
                            cy = cy,
                            radius = radius,
                            arcFraction = arcFraction,
                            trackColor = colors.cardBorder,
                            sunStart = Color(0xFFFBBF24),
                            sunEnd = accentA
                        )
                    }

                    ClockStyle.BREATHING_PULSE -> {
                        drawBreathingPulse(
                            cx = cx,
                            cy = cy,
                            radius = radius,
                            arcFraction = arcFraction,
                            pulse = pulse,
                            trackColor = colors.cardBorder,
                            accentA = accentA,
                            accentB = accentB
                        )
                    }

                    ClockStyle.FLIP_CLOCK -> Unit
                }
            }

            // Center readout (text color & contrast crisp in both dark and light modes)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 24.dp)
            ) {
                if (!subjectName.isNullOrBlank()) {
                    Text(
                        text = subjectName,
                        color = accentA,
                        fontSize = if (isFullscreen) 14.sp else 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                }

                Text(
                    text = timer.formattedClock,
                    style = timer.clockFont.toClockTextStyle(
                        fontSize = if (isFullscreen) 58.sp else 48.sp,
                        color = if (isFullscreen) Color.White else colors.textPrimary
                    ),
                    maxLines = 1
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = statusText,
                    color = if (isFullscreen) Color(0xFF94A3B8) else colors.textSecondary,
                    fontSize = if (isFullscreen) 13.sp else 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun FlipClockStyleView(
    timer: TimerUiState,
    accentA: Color,
    accentB: Color,
    arcFraction: Float,
    statusText: String,
    subjectName: String?,
    isFullscreen: Boolean
) {
    val colors = StudyFlowTheme.colors
    val display = timer.formattedClock
    val parts = display.split(":")
    val cardBg = if (isFullscreen || colors.isDark) Color(0xFF101727) else Color(0xFFFFFFFF)
    val textColor = if (isFullscreen) Color.White else colors.textPrimary
    val tileSize = if (isFullscreen) 78.dp else 66.dp

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp)
    ) {
        if (!subjectName.isNullOrBlank()) {
            Text(
                text = subjectName,
                color = accentA,
                fontSize = if (isFullscreen) 14.sp else 12.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(10.dp))
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            parts.forEachIndexed { idx, part ->
                Box(
                    modifier = Modifier
                        .size(width = tileSize, height = tileSize + 10.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(cardBg)
                        .border(1.dp, colors.cardBorder, RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = part,
                        style = timer.clockFont.toClockTextStyle(
                            fontSize = if (isFullscreen) 40.sp else 34.sp,
                            color = textColor
                        )
                    )
                    // Center flip hinge line
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(Color.Black.copy(alpha = if (colors.isDark || isFullscreen) 0.48f else 0.12f))
                    )
                }
                if (idx < parts.lastIndex) {
                    Text(
                        text = ":",
                        color = accentA,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Crisp progress bar under flip tiles
        Box(
            modifier = Modifier
                .width(if (isFullscreen) 220.dp else 188.dp)
                .height(4.dp)
                .clip(RoundedCornerShape(50))
                .background(colors.pillBg)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(arcFraction.coerceIn(0f, 1f))
                    .height(4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Brush.horizontalGradient(listOf(accentA, accentB)))
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = statusText,
            color = if (isFullscreen) Color(0xFF94A3B8) else colors.textSecondary,
            fontSize = if (isFullscreen) 13.sp else 11.5.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

private fun offsetToMinutes(offset: Offset, cx: Float, cy: Float, minMin: Int, maxMin: Int): Int {
    val angleRad = atan2((offset.y - cy).toDouble(), (offset.x - cx).toDouble())
    // Convert so 12 o'clock (-PI/2) is 0 and goes clockwise 0..360
    var deg = Math.toDegrees(angleRad) + 90.0
    if (deg < 0.0) deg += 360.0
    val fraction = (deg / 360.0).coerceIn(0.0, 1.0)
    val raw = (fraction * maxMin).roundToInt()
    return raw.coerceIn(minMin, maxMin)
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawDialKnob(
    cx: Float,
    cy: Float,
    radius: Float,
    arcFraction: Float,
    color: Color
) {
    val angleRad = (-90.0 + arcFraction * 360.0) * (PI / 180.0)
    val kx = cx + cos(angleRad).toFloat() * radius
    val ky = cy + sin(angleRad).toFloat() * radius
    // Soft outer glow halo (no GPU blur!)
    drawCircle(color = color.copy(alpha = 0.28f), radius = 12.dp.toPx(), center = Offset(kx, ky))
    drawCircle(color = color, radius = 6.dp.toPx(), center = Offset(kx, ky))
    drawCircle(color = Color.White, radius = 2.6.dp.toPx(), center = Offset(kx, ky))
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawClassicRing(
    cx: Float,
    cy: Float,
    radius: Float,
    arcFraction: Float,
    trackColor: Color,
    accentA: Color,
    accentB: Color,
    trackStroke: Float,
    progressStroke: Float,
    showKnob: Boolean
) {
    val topLeft = Offset(cx - radius, cy - radius)
    val sz = Size(radius * 2f, radius * 2f)

    // Subtle 60 tick marks inside the ring
    val tickOuter = radius - 9.dp.toPx()
    for (i in 0 until 60) {
        val isMajor = i % 5 == 0
        val angle = (i * 6.0 - 90.0) * (PI / 180.0)
        val inner = tickOuter - (if (isMajor) 6.dp.toPx() else 3.dp.toPx())
        drawLine(
            color = trackColor.copy(alpha = if (isMajor) 0.30f else 0.14f),
            start = Offset(cx + cos(angle).toFloat() * inner, cy + sin(angle).toFloat() * inner),
            end = Offset(cx + cos(angle).toFloat() * tickOuter, cy + sin(angle).toFloat() * tickOuter),
            strokeWidth = if (isMajor) 1.5.dp.toPx() else 0.9.dp.toPx(),
            cap = StrokeCap.Round
        )
    }

    // Track ring (~4.5dp)
    drawArc(
        color = trackColor,
        startAngle = -90f,
        sweepAngle = 360f,
        useCenter = false,
        topLeft = topLeft,
        size = sz,
        style = Stroke(width = trackStroke, cap = StrokeCap.Round)
    )

    // Subtle glow halo behind active arc
    drawArc(
        color = accentA.copy(alpha = 0.18f),
        startAngle = -90f,
        sweepAngle = arcFraction * 360f,
        useCenter = false,
        topLeft = topLeft,
        size = sz,
        style = Stroke(width = progressStroke * 2.8f, cap = StrokeCap.Round)
    )

    // Crisp thin progress arc (~3.5dp)
    drawArc(
        brush = Brush.sweepGradient(
            colors = listOf(accentA, accentB, accentA),
            center = Offset(cx, cy)
        ),
        startAngle = -90f,
        sweepAngle = arcFraction * 360f,
        useCenter = false,
        topLeft = topLeft,
        size = sz,
        style = Stroke(width = progressStroke, cap = StrokeCap.Round)
    )

    if (showKnob) {
        drawDialKnob(cx, cy, radius, arcFraction, accentA)
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawNeonGlowRing(
    cx: Float,
    cy: Float,
    radius: Float,
    arcFraction: Float,
    accentA: Color,
    accentB: Color,
    trackStroke: Float,
    pulse: Float
) {
    val topLeft = Offset(cx - radius, cy - radius)
    val sz = Size(radius * 2f, radius * 2f)
    drawCircle(color = accentA.copy(alpha = 0.08f), radius = radius, center = Offset(cx, cy), style = Stroke(trackStroke))
    // Multi-pass layered neon aura (zero blur shader)
    drawArc(
        color = accentA.copy(alpha = 0.12f + 0.06f * pulse),
        startAngle = -90f,
        sweepAngle = arcFraction * 360f,
        useCenter = false,
        topLeft = topLeft,
        size = sz,
        style = Stroke(width = 16.dp.toPx(), cap = StrokeCap.Round)
    )
    drawArc(
        color = accentB.copy(alpha = 0.25f),
        startAngle = -90f,
        sweepAngle = arcFraction * 360f,
        useCenter = false,
        topLeft = topLeft,
        size = sz,
        style = Stroke(width = 9.dp.toPx(), cap = StrokeCap.Round)
    )
    drawArc(
        brush = Brush.sweepGradient(listOf(accentA, accentB, accentA), Offset(cx, cy)),
        startAngle = -90f,
        sweepAngle = arcFraction * 360f,
        useCenter = false,
        topLeft = topLeft,
        size = sz,
        style = Stroke(width = 3.8.dp.toPx(), cap = StrokeCap.Round)
    )
    drawDialKnob(cx, cy, radius, arcFraction, accentA)
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawMinimalRing(
    cx: Float,
    cy: Float,
    radius: Float,
    arcFraction: Float,
    trackColor: Color,
    accent: Color,
    showKnob: Boolean
) {
    val topLeft = Offset(cx - radius, cy - radius)
    val sz = Size(radius * 2f, radius * 2f)
    drawArc(
        color = trackColor,
        startAngle = -90f,
        sweepAngle = 360f,
        useCenter = false,
        topLeft = topLeft,
        size = sz,
        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
    )
    drawArc(
        color = accent,
        startAngle = -90f,
        sweepAngle = arcFraction * 360f,
        useCenter = false,
        topLeft = topLeft,
        size = sz,
        style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round)
    )
    if (showKnob) {
        drawDialKnob(cx, cy, radius, arcFraction, accent)
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawHourglassBackdrop(
    cx: Float,
    cy: Float,
    radius: Float,
    progress: Float,
    isRunning: Boolean,
    phase: Float,
    trackColor: Color,
    accentA: Color,
    accentB: Color
) {
    // Outer ring framing
    drawCircle(color = trackColor, radius = radius, center = Offset(cx, cy), style = Stroke(width = 3.dp.toPx()))
    drawArc(
        brush = Brush.sweepGradient(listOf(accentA, accentB, accentA), Offset(cx, cy)),
        startAngle = -90f,
        sweepAngle = progress * 360f,
        useCenter = false,
        topLeft = Offset(cx - radius, cy - radius),
        size = Size(radius * 2f, radius * 2f),
        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
    )

    val hgW = radius * 0.62f
    val hgH = radius * 0.72f
    val top = cy - hgH
    val bot = cy + hgH

    // Upper & lower subtle triangle chambers
    val upperPath = Path().apply {
        moveTo(cx - hgW, top)
        lineTo(cx + hgW, top)
        lineTo(cx, cy)
        close()
    }
    val lowerPath = Path().apply {
        moveTo(cx, cy)
        lineTo(cx + hgW, bot)
        lineTo(cx - hgW, bot)
        close()
    }
    drawPath(upperPath, color = accentA.copy(alpha = 0.08f))
    drawPath(lowerPath, color = accentB.copy(alpha = 0.08f))

    // Filled sand proportional to progress
    val sandBottom = bot - (bot - cy) * progress.coerceIn(0f, 1f)
    clipPath(lowerPath) {
        drawRect(
            color = accentA.copy(alpha = 0.22f),
            topLeft = Offset(cx - hgW, sandBottom),
            size = Size(hgW * 2f, bot - sandBottom)
        )
    }

    if (isRunning) {
        for (i in 0..3) {
            val yFrac = ((phase + i * 0.25f) % 1f)
            drawCircle(
                color = accentA.copy(alpha = 0.65f * (1f - yFrac)),
                radius = 2.dp.toPx(),
                center = Offset(cx, cy + yFrac * hgH * 0.85f)
            )
        }
    }

    // Crisp hourglass frame strokes
    drawPath(upperPath, color = trackColor, style = Stroke(1.6.dp.toPx(), cap = StrokeCap.Round))
    drawPath(lowerPath, color = trackColor, style = Stroke(1.6.dp.toPx(), cap = StrokeCap.Round))
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawPlanetOrbit(
    cx: Float,
    cy: Float,
    radius: Float,
    arcFraction: Float,
    phase: Float,
    trackColor: Color,
    accentA: Color,
    accentB: Color
) {
    // Inner & outer concentric orbit paths
    drawCircle(color = trackColor.copy(alpha = 0.4f), radius = radius * 0.78f, center = Offset(cx, cy), style = Stroke(1.dp.toPx()))
    drawCircle(color = trackColor, radius = radius, center = Offset(cx, cy), style = Stroke(2.2.dp.toPx()))
    drawArc(
        brush = Brush.sweepGradient(listOf(accentA, accentB, accentA), Offset(cx, cy)),
        startAngle = -90f,
        sweepAngle = arcFraction * 360f,
        useCenter = false,
        topLeft = Offset(cx - radius, cy - radius),
        size = Size(radius * 2f, radius * 2f),
        style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round)
    )

    // Orbiting planet on outer ring
    val pAngle = (phase * 2f * PI).toFloat()
    val px = cx + cos(pAngle) * radius
    val py = cy + sin(pAngle) * radius
    drawCircle(color = accentB.copy(alpha = 0.28f), radius = 14.dp.toPx(), center = Offset(px, py))
    drawCircle(color = accentB, radius = 6.5.dp.toPx(), center = Offset(px, py))
    drawOval(
        color = Color.White.copy(alpha = 0.65f),
        topLeft = Offset(px - 10.dp.toPx(), py - 3.dp.toPx()),
        size = Size(20.dp.toPx(), 6.dp.toPx()),
        style = Stroke(1.2.dp.toPx())
    )

    // Secondary moon on inner orbit
    val mAngle = (-phase * 4f * PI).toFloat()
    val mx = cx + cos(mAngle) * radius * 0.78f
    val my = cy + sin(mAngle) * radius * 0.78f
    drawCircle(color = accentA.copy(alpha = 0.85f), radius = 3.5.dp.toPx(), center = Offset(mx, my))
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawLiquidWave(
    cx: Float,
    cy: Float,
    radius: Float,
    fillFraction: Float,
    phase: Float,
    trackColor: Color,
    waveA: Color,
    waveB: Color
) {
    val circlePath = Path().apply {
        addOval(
            androidx.compose.ui.geometry.Rect(
                left = cx - radius,
                top = cy - radius,
                right = cx + radius,
                bottom = cy + radius
            )
        )
    }

    clipPath(circlePath) {
        val waterTop = cy + radius - (radius * 2f * fillFraction)
        val waveAmp = 7.dp.toPx()
        val shift = phase * 2f * PI.toFloat()

        // Back translucent wave
        val pathBack = Path().apply {
            moveTo(cx - radius, cy + radius)
            lineTo(cx - radius, waterTop)
            var x = cx - radius
            while (x <= cx + radius + 8f) {
                val t = ((x - (cx - radius)) / (radius * 2f)) * 2f * PI.toFloat()
                val y = waterTop + sin(t + shift + 1.4f) * waveAmp
                lineTo(x, y)
                x += 8f
            }
            lineTo(cx + radius, cy + radius)
            close()
        }
        drawPath(pathBack, color = waveB.copy(alpha = 0.16f))

        // Front wave
        val pathFront = Path().apply {
            moveTo(cx - radius, cy + radius)
            lineTo(cx - radius, waterTop)
            var x = cx - radius
            while (x <= cx + radius + 8f) {
                val t = ((x - (cx - radius)) / (radius * 2f)) * 2f * PI.toFloat()
                val y = waterTop + sin(t * 1.15f - shift) * (waveAmp * 0.85f)
                lineTo(x, y)
                x += 8f
            }
            lineTo(cx + radius, cy + radius)
            close()
        }
        drawPath(pathFront, color = waveA.copy(alpha = 0.22f))
    }

    drawCircle(color = trackColor, radius = radius, center = Offset(cx, cy), style = Stroke(3.dp.toPx()))
    drawDialKnob(cx, cy, radius, fillFraction, waveA)
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawSunriseArc(
    cx: Float,
    cy: Float,
    radius: Float,
    arcFraction: Float,
    trackColor: Color,
    sunStart: Color,
    sunEnd: Color
) {
    // Horizon glow line
    val horizonY = cy + radius * 0.42f
    drawLine(
        brush = Brush.horizontalGradient(listOf(Color.Transparent, sunStart.copy(alpha = 0.55f), Color.Transparent)),
        start = Offset(cx - radius * 0.88f, horizonY),
        end = Offset(cx + radius * 0.88f, horizonY),
        strokeWidth = 2.dp.toPx(),
        cap = StrokeCap.Round
    )

    // Upper 180-degree sunrise arc
    val topLeft = Offset(cx - radius, cy - radius * 0.58f)
    val sz = Size(radius * 2f, radius * 2f)
    drawArc(
        color = trackColor,
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = topLeft,
        size = sz,
        style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
    )
    drawArc(
        brush = Brush.horizontalGradient(listOf(sunStart, sunEnd)),
        startAngle = 180f,
        sweepAngle = arcFraction * 180f,
        useCenter = false,
        topLeft = topLeft,
        size = sz,
        style = Stroke(width = 4.5.dp.toPx(), cap = StrokeCap.Round)
    )

    // Rising sun orb along the arc
    val orbAngle = (180.0 + arcFraction * 180.0) * (PI / 180.0)
    val ox = cx + cos(orbAngle).toFloat() * radius
    val oy = (cy - radius * 0.58f + radius) + sin(orbAngle).toFloat() * radius
    drawCircle(color = sunStart.copy(alpha = 0.28f), radius = 15.dp.toPx(), center = Offset(ox, oy))
    drawCircle(color = sunStart, radius = 7.dp.toPx(), center = Offset(ox, oy))
    drawCircle(color = Color.White, radius = 3.dp.toPx(), center = Offset(ox, oy))
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawBreathingPulse(
    cx: Float,
    cy: Float,
    radius: Float,
    arcFraction: Float,
    pulse: Float,
    trackColor: Color,
    accentA: Color,
    accentB: Color
) {
    // Layered calm breathing concentric rings
    drawCircle(
        color = accentA.copy(alpha = 0.08f + 0.08f * (1f - pulse)),
        radius = radius * (0.76f + 0.16f * pulse),
        center = Offset(cx, cy)
    )
    drawCircle(
        color = accentB.copy(alpha = 0.06f + 0.07f * pulse),
        radius = radius * (0.86f + 0.12f * (1f - pulse)),
        center = Offset(cx, cy),
        style = Stroke(width = 2.dp.toPx())
    )
    drawCircle(color = trackColor, radius = radius, center = Offset(cx, cy), style = Stroke(3.dp.toPx()))
    drawArc(
        brush = Brush.sweepGradient(listOf(accentA, accentB, accentA), Offset(cx, cy)),
        startAngle = -90f,
        sweepAngle = arcFraction * 360f,
        useCenter = false,
        topLeft = Offset(cx - radius, cy - radius),
        size = Size(radius * 2f, radius * 2f),
        style = Stroke(width = 3.8.dp.toPx(), cap = StrokeCap.Round)
    )
    drawDialKnob(cx, cy, radius, arcFraction, accentA)
}
