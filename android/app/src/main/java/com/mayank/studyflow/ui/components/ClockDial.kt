package com.mayank.studyflow.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mayank.studyflow.data.ClockStyle
import com.mayank.studyflow.data.TimerMode
import com.mayank.studyflow.ui.theme.LocalStudyPalette
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Renders ALL 9 Clock Styles natively at 60-120fps:
 * Classic Ring (crisp 4.5dp stroke / 3.5dp track / 60 ticks / slim r=5.5dp knob, ZERO blur),
 * Neon Glow, Minimal Dial, Flip Clock, Hourglass, Planet Orbit, Liquid Wave, Sunrise Arc,
 * and Breathing Pulse. Supports outer-ring drag and optional sensor tilt parallax.
 */
@Composable
fun ClockDial(
    style: ClockStyle,
    mode: TimerMode,
    progress: Float,
    timeText: String,
    subtitle: String,
    isRunning: Boolean,
    dragEnabled: Boolean,
    maxMinutes: Int,
    onMinutesDragged: (Int) -> Unit,
    dialSize: Dp = 264.dp,
    tiltX: Float = 0f,
    tiltY: Float = 0f,
    tiltEnabled: Boolean = false,
    miniMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    val p = LocalStudyPalette.current
    val anim = rememberInfiniteTransition(label = "clockAnim")
    val wavePhase by anim.animateFloat(
        initialValue = 0f,
        targetValue = 2f * PI.toFloat(),
        animationSpec = infiniteRepeatable(tween(if (isRunning) 2600 else 5200, easing = LinearEasing), RepeatMode.Restart),
        label = "wavePhase"
    )
    val breathe by anim.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(tween(3400, easing = LinearEasing), RepeatMode.Reverse),
        label = "breathe"
    )

    val safeProgress = progress.coerceIn(0f, 1f)
    val tiltMod = if (tiltEnabled) {
        Modifier.graphicsLayer {
            rotationY = (tiltX * 9f).coerceIn(-10f, 10f)
            rotationX = (-tiltY * 9f).coerceIn(-10f, 10f)
            cameraDistance = 12f * density
        }
    } else Modifier

    val dragMod = if (dragEnabled && mode != TimerMode.TIMER) {
        Modifier.pointerInput(maxMinutes, mode) {
            detectDragGestures { change, _ ->
                val cx = size.width / 2f
                val cy = size.height / 2f
                val dx = change.position.x - cx
                val dy = change.position.y - cy
                val dist = hypot(dx, dy)
                if (dist > size.width * 0.24f) {
                    var angle = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat() + 90f
                    if (angle < 0f) angle += 360f
                    val mins = ((angle / 360f) * maxMinutes).roundToInt().coerceIn(1, maxMinutes)
                    onMinutesDragged(mins)
                }
            }
        }
    } else Modifier

    Box(
        modifier = modifier
            .size(dialSize)
            .then(tiltMod)
            .then(dragMod),
        contentAlignment = Alignment.Center
    ) {
        when (style) {
            ClockStyle.FLIP -> {
                if (miniMode) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        listOf("25", "00").forEach { seg ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (p.isDark) Color(0xFF0E1525) else Color.White)
                                    .border(1.dp, p.accent.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                                    .padding(horizontal = 5.dp, vertical = 7.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(seg, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = p.textPrimary)
                            }
                        }
                    }
                } else {
                    FlipClockDisplay(
                        timeText = timeText,
                        subtitle = subtitle,
                        progress = safeProgress,
                        accent = p.accent,
                        accent2 = p.accent2
                    )
                }
            }
            ClockStyle.HOURGLASS -> {
                if (miniMode) {
                    Canvas(modifier = Modifier.size(dialSize * 0.72f)) {
                        val w = size.width; val h = size.height; val cx = w / 2f; val cy = h / 2f
                        val frame = Path().apply {
                            moveTo(w * 0.18f, h * 0.08f); lineTo(w * 0.82f, h * 0.08f)
                            lineTo(cx + 2.dp.toPx(), cy); lineTo(w * 0.82f, h * 0.92f)
                            lineTo(w * 0.18f, h * 0.92f); lineTo(cx - 2.dp.toPx(), cy); close()
                        }
                        val bot = Path().apply {
                            moveTo(w * 0.22f, h * 0.90f); lineTo(w * 0.78f, h * 0.90f)
                            lineTo(cx + w * 0.10f, h * 0.66f); lineTo(cx - w * 0.10f, h * 0.66f); close()
                        }
                        drawPath(bot, Brush.verticalGradient(listOf(p.accent2, p.accent)))
                        drawPath(frame, p.textPrimary.copy(alpha = 0.65f), style = Stroke(width = 1.8.dp.toPx()))
                    }
                } else {
                    HourglassDisplay(
                        progress = safeProgress,
                        timeText = timeText,
                        subtitle = subtitle,
                        accent = p.accent,
                        accent2 = p.accent2,
                        isRunning = isRunning
                    )
                }
            }
            else -> {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val edgePad = if (miniMode) 6.dp.toPx() else 18.dp.toPx()
                    val radius = (size.minDimension / 2f) - edgePad
                    val topLeft = Offset(cx - radius, cy - radius)
                    val arcSize = Size(radius * 2f, radius * 2f)
                    val sweep = (safeProgress * 360f).coerceIn(0f, 360f)
                    val angleRad = Math.toRadians((sweep - 90f).toDouble())
                    val knob = Offset(
                        cx + cos(angleRad).toFloat() * radius,
                        cy + sin(angleRad).toFloat() * radius
                    )

                    when (style) {
                        ClockStyle.CLASSIC -> {
                            // Sharp matte face, ZERO blurry fog/aura
                            drawCircle(
                                color = if (p.isDark) Color(0xCC091121) else Color(0xEBFFFFFF),
                                radius = radius - 10.dp.toPx(),
                                center = Offset(cx, cy)
                            )
                            // Thin 3.5dp track
                            drawArc(
                                color = p.textMuted.copy(alpha = 0.22f),
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
                            )
                            // 60 crisp ticks
                            for (i in 0 until 60) {
                                val a = Math.toRadians((i * 6 - 90).toDouble())
                                val isMajor = i % 5 == 0
                                val inner = radius - (if (isMajor) 14.dp.toPx() else 9.dp.toPx())
                                val outer = radius - 4.dp.toPx()
                                drawLine(
                                    color = if (isMajor) p.textPrimary.copy(alpha = 0.45f) else p.textMuted.copy(alpha = 0.22f),
                                    start = Offset(cx + cos(a).toFloat() * inner, cy + sin(a).toFloat() * inner),
                                    end = Offset(cx + cos(a).toFloat() * outer, cy + sin(a).toFloat() * outer),
                                    strokeWidth = if (isMajor) 1.6.dp.toPx() else 1.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                            }
                            // Thin 4.5dp progress stroke
                            if (sweep > 0.5f) {
                                drawArc(
                                    brush = Brush.sweepGradient(listOf(p.accent, p.accent2, p.accent)),
                                    startAngle = -90f,
                                    sweepAngle = sweep,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = Stroke(width = 4.5.dp.toPx(), cap = StrokeCap.Round)
                                )
                            }
                            // Slim r=5.5dp knob
                            drawCircle(Color.White, radius = 5.5.dp.toPx(), center = knob)
                            drawCircle(p.accent, radius = 3.2.dp.toPx(), center = knob)
                        }

                        ClockStyle.NEON_GLOW -> {
                            drawCircle(
                                color = if (p.isDark) Color(0xD8050A18) else Color(0xECFFFFFF),
                                radius = radius - 8.dp.toPx(),
                                center = Offset(cx, cy)
                            )
                            drawArc(
                                color = p.accent.copy(alpha = 0.16f),
                                startAngle = 0f, sweepAngle = 360f, useCenter = false,
                                topLeft = topLeft, size = arcSize,
                                style = Stroke(width = 10.dp.toPx())
                            )
                            drawArc(
                                color = p.accent.copy(alpha = 0.28f),
                                startAngle = -90f, sweepAngle = sweep, useCenter = false,
                                topLeft = topLeft, size = arcSize,
                                style = Stroke(width = 13.dp.toPx(), cap = StrokeCap.Round)
                            )
                            drawArc(
                                brush = Brush.sweepGradient(listOf(p.accent, p.accent2, p.accent)),
                                startAngle = -90f, sweepAngle = sweep, useCenter = false,
                                topLeft = topLeft, size = arcSize,
                                style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
                            )
                            drawCircle(p.accent2.copy(alpha = 0.35f), radius = 11.dp.toPx(), center = knob)
                            drawCircle(Color.White, radius = 5.5.dp.toPx(), center = knob)
                        }

                        ClockStyle.MINIMAL -> {
                            for (i in 0 until 12) {
                                val a = Math.toRadians((i * 30 - 90).toDouble())
                                drawCircle(
                                    color = if (i * 30 <= sweep) p.accent else p.textMuted.copy(alpha = 0.25f),
                                    radius = if (i % 3 == 0) 3.dp.toPx() else 1.8.dp.toPx(),
                                    center = Offset(cx + cos(a).toFloat() * (radius - 10.dp.toPx()), cy + sin(a).toFloat() * (radius - 10.dp.toPx()))
                                )
                            }
                            drawArc(
                                color = p.textMuted.copy(alpha = 0.18f),
                                startAngle = 0f, sweepAngle = 360f, useCenter = false,
                                topLeft = topLeft, size = arcSize,
                                style = Stroke(width = 2.dp.toPx())
                            )
                            drawArc(
                                color = p.accent,
                                startAngle = -90f, sweepAngle = sweep, useCenter = false,
                                topLeft = topLeft, size = arcSize,
                                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                            )
                            drawCircle(p.accent, radius = 4.5.dp.toPx(), center = knob)
                        }

                        ClockStyle.PLANET -> {
                            // Subtle tilted orbit rings
                            drawCircle(
                                color = p.textMuted.copy(alpha = 0.20f),
                                radius = radius,
                                center = Offset(cx, cy),
                                style = Stroke(width = 1.6.dp.toPx())
                            )
                            drawCircle(
                                color = p.textMuted.copy(alpha = 0.12f),
                                radius = radius * 0.78f,
                                center = Offset(cx, cy),
                                style = Stroke(width = 1.2.dp.toPx())
                            )
                            drawArc(
                                brush = Brush.sweepGradient(listOf(p.accent, p.accent2, p.accent)),
                                startAngle = -90f, sweepAngle = sweep, useCenter = false,
                                topLeft = topLeft, size = arcSize,
                                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                            )
                            // Orbiting planet
                            drawCircle(p.accent2.copy(alpha = 0.30f), radius = 14.dp.toPx(), center = knob)
                            drawCircle(
                                brush = Brush.radialGradient(listOf(Color.White, p.accent), center = Offset(knob.x - 3f, knob.y - 3f), radius = 14f),
                                radius = 8.dp.toPx(),
                                center = knob
                            )
                            // Inner moon
                            val ma = Math.toRadians((wavePhase * 57.2958f).toDouble())
                            val mPos = Offset(cx + cos(ma).toFloat() * radius * 0.78f, cy + sin(ma).toFloat() * radius * 0.78f)
                            drawCircle(Color(0xFFE2E8F0), radius = 3.5.dp.toPx(), center = mPos)
                        }

                        ClockStyle.LIQUID_WAVE -> {
                            // Outer thin ring
                            drawCircle(
                                color = p.accent.copy(alpha = 0.25f),
                                radius = radius,
                                center = Offset(cx, cy),
                                style = Stroke(width = 3.5.dp.toPx())
                            )
                            // Rising wave clipped inside circle via sampled polygon
                            val rIn = radius - 6.dp.toPx()
                            val fillY = cy + rIn - (2f * rIn * safeProgress.coerceAtLeast(0.08f))
                            val wavePath = Path().apply {
                                val steps = 48
                                var started = false
                                for (i in 0..steps) {
                                    val x = cx - rIn + (2f * rIn * i / steps)
                                    val dx = x - cx
                                    val maxDy = kotlin.math.sqrt((rIn * rIn - dx * dx).coerceAtLeast(0f))
                                    val rawY = fillY + sin(wavePhase + i * 0.34f) * 6.dp.toPx()
                                    val clampedY = rawY.coerceIn(cy - maxDy, cy + maxDy)
                                    if (!started) { moveTo(x, clampedY); started = true } else lineTo(x, clampedY)
                                }
                                for (i in steps downTo 0) {
                                    val x = cx - rIn + (2f * rIn * i / steps)
                                    val dx = x - cx
                                    val maxDy = kotlin.math.sqrt((rIn * rIn - dx * dx).coerceAtLeast(0f))
                                    lineTo(x, cy + maxDy)
                                }
                                close()
                            }
                            drawPath(
                                path = wavePath,
                                brush = Brush.verticalGradient(listOf(p.accent2.copy(alpha = 0.42f), p.accent.copy(alpha = 0.22f)))
                            )
                            drawArc(
                                brush = Brush.sweepGradient(listOf(p.accent, p.accent2, p.accent)),
                                startAngle = -90f, sweepAngle = sweep, useCenter = false,
                                topLeft = topLeft, size = arcSize,
                                style = Stroke(width = 4.5.dp.toPx(), cap = StrokeCap.Round)
                            )
                            drawCircle(Color.White, radius = 5.5.dp.toPx(), center = knob)
                        }

                        ClockStyle.SUNRISE_ARC -> {
                            // 240-degree horizon arc with rising sun bead
                            val start = 150f
                            val span = 240f
                            drawArc(
                                color = p.textMuted.copy(alpha = 0.22f),
                                startAngle = start, sweepAngle = span, useCenter = false,
                                topLeft = topLeft, size = arcSize,
                                style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                            )
                            val arcSweep = span * safeProgress
                            drawArc(
                                brush = Brush.horizontalGradient(listOf(Color(0xFFF59E0B), Color(0xFFFB7185), p.accent2)),
                                startAngle = start, sweepAngle = arcSweep, useCenter = false,
                                topLeft = topLeft, size = arcSize,
                                style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
                            )
                            // Horizon base line
                            drawLine(
                                color = p.textMuted.copy(alpha = 0.30f),
                                start = Offset(cx - radius * 0.72f, cy + radius * 0.46f),
                                end = Offset(cx + radius * 0.72f, cy + radius * 0.46f),
                                strokeWidth = 1.6.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                            val sunAng = Math.toRadians((start + arcSweep).toDouble())
                            val sun = Offset(cx + cos(sunAng).toFloat() * radius, cy + sin(sunAng).toFloat() * radius)
                            drawCircle(Color(0xFFFBBF24).copy(alpha = 0.34f), radius = 14.dp.toPx(), center = sun)
                            drawCircle(Color(0xFFFEF08A), radius = 7.dp.toPx(), center = sun)
                        }

                        ClockStyle.BREATHING_PULSE -> {
                            val rPulse = radius * (if (isRunning) breathe else 1f)
                            drawCircle(
                                color = p.accent.copy(alpha = 0.14f),
                                radius = rPulse,
                                center = Offset(cx, cy),
                                style = Stroke(width = 2.dp.toPx())
                            )
                            drawCircle(
                                color = p.accent2.copy(alpha = 0.10f),
                                radius = radius * (if (isRunning) (2f - breathe) else 0.90f),
                                center = Offset(cx, cy)
                            )
                            drawArc(
                                color = p.textMuted.copy(alpha = 0.22f),
                                startAngle = 0f, sweepAngle = 360f, useCenter = false,
                                topLeft = topLeft, size = arcSize,
                                style = Stroke(width = 3.5.dp.toPx())
                            )
                            drawArc(
                                brush = Brush.sweepGradient(listOf(p.accent, p.accent2, p.accent)),
                                startAngle = -90f, sweepAngle = sweep, useCenter = false,
                                topLeft = topLeft, size = arcSize,
                                style = Stroke(width = 4.5.dp.toPx(), cap = StrokeCap.Round)
                            )
                            drawCircle(Color.White, radius = 5.5.dp.toPx(), center = knob)
                        }

                        else -> {}
                    }
                }

                if (!miniMode) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(p.accent.copy(alpha = 0.18f))
                                .padding(horizontal = 10.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = when (mode) {
                                    TimerMode.FOCUS -> "FOCUS"
                                    TimerMode.TIMER -> "TIMER MODE"
                                    TimerMode.BREAK -> "BREAK"
                                },
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = p.accent,
                                letterSpacing = 1.sp
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = timeText,
                            fontSize = if (timeText.length > 5) 36.sp else 48.sp,
                            fontWeight = FontWeight.Bold,
                            color = p.textPrimary,
                            letterSpacing = 1.sp
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = subtitle,
                            fontSize = 11.5.sp,
                            color = p.textMuted,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FlipClockDisplay(
    timeText: String,
    subtitle: String,
    progress: Float,
    accent: Color,
    accent2: Color
) {
    val p = LocalStudyPalette.current
    val parts = remember(timeText) { timeText.split(":") }
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            parts.forEachIndexed { idx, seg ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (p.isDark) Color(0xFF0E1525) else Color(0xFFFFFFFF))
                        .border(BorderStroke(1.dp, accent.copy(alpha = 0.45f)), RoundedCornerShape(16.dp))
                        .padding(horizontal = 16.dp, vertical = 18.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(width = 48.dp, height = 1.dp)
                            .background(Color.Black.copy(alpha = if (p.isDark) 0.45f else 0.14f))
                    )
                    Text(
                        text = seg,
                        fontSize = if (parts.size >= 3) 34.sp else 46.sp,
                        fontWeight = FontWeight.Bold,
                        color = p.textPrimary
                    )
                }
                if (idx < parts.lastIndex) {
                    Text(":", fontSize = 34.sp, fontWeight = FontWeight.Bold, color = accent)
                }
            }
        }
        Box(
            modifier = Modifier
                .size(width = 180.dp, height = 5.dp)
                .clip(RoundedCornerShape(50))
                .background(p.textMuted.copy(alpha = 0.2f))
        ) {
            Box(
                modifier = Modifier
                    .size(width = 180.dp * progress, height = 5.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Brush.horizontalGradient(listOf(accent, accent2)))
            )
        }
        Text(subtitle, fontSize = 12.sp, color = p.textMuted)
    }
}

@Composable
private fun HourglassDisplay(
    progress: Float,
    timeText: String,
    subtitle: String,
    accent: Color,
    accent2: Color,
    isRunning: Boolean
) {
    val p = LocalStudyPalette.current
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Canvas(modifier = Modifier.size(132.dp)) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h / 2f
            val frame = Path().apply {
                moveTo(w * 0.20f, h * 0.08f)
                lineTo(w * 0.80f, h * 0.08f)
                lineTo(cx + 5.dp.toPx(), cy)
                lineTo(w * 0.80f, h * 0.92f)
                lineTo(w * 0.20f, h * 0.92f)
                lineTo(cx - 5.dp.toPx(), cy)
                close()
            }
            // Bottom sand (grows with progress)
            val botFill = progress.coerceIn(0.05f, 1f)
            val botPath = Path().apply {
                moveTo(w * 0.23f, h * 0.90f)
                lineTo(w * 0.77f, h * 0.90f)
                lineTo(cx + (w * 0.26f) * (1f - botFill), h * (0.90f - 0.36f * botFill))
                lineTo(cx - (w * 0.26f) * (1f - botFill), h * (0.90f - 0.36f * botFill))
                close()
            }
            drawPath(botPath, Brush.verticalGradient(listOf(accent2, accent)))
            // Top sand (shrinks with progress)
            val topRemain = (1f - progress).coerceIn(0f, 1f)
            if (topRemain > 0.02f) {
                val topY = h * (0.47f - 0.34f * topRemain)
                val halfW = (w * 0.25f) * topRemain
                val topPath = Path().apply {
                    moveTo(cx - halfW, topY)
                    lineTo(cx + halfW, topY)
                    lineTo(cx + 2.dp.toPx(), cy - 2.dp.toPx())
                    lineTo(cx - 2.dp.toPx(), cy - 2.dp.toPx())
                    close()
                }
                drawPath(topPath, accent.copy(alpha = 0.82f))
            }
            if (isRunning && topRemain > 0.02f) {
                drawLine(accent2, Offset(cx, cy), Offset(cx, h * 0.88f), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
            }
            drawPath(frame, p.textPrimary.copy(alpha = 0.55f), style = Stroke(width = 3.dp.toPx()))
            drawLine(p.textPrimary, Offset(w * 0.16f, h * 0.08f), Offset(w * 0.84f, h * 0.08f), strokeWidth = 4.dp.toPx(), cap = StrokeCap.Round)
            drawLine(p.textPrimary, Offset(w * 0.16f, h * 0.92f), Offset(w * 0.84f, h * 0.92f), strokeWidth = 4.dp.toPx(), cap = StrokeCap.Round)
        }
        Text(timeText, fontSize = 36.sp, fontWeight = FontWeight.Bold, color = p.textPrimary)
        Text(subtitle, fontSize = 12.sp, color = p.textMuted)
    }
}
