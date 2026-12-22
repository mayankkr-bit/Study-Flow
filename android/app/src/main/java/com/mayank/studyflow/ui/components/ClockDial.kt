package com.mayank.studyflow.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mayank.studyflow.data.ClockFont
import com.mayank.studyflow.data.ClockStyle
import com.mayank.studyflow.data.TimerMode
import com.mayank.studyflow.service.TimerService
import com.mayank.studyflow.ui.theme.LocalStudyFlowColors
import com.mayank.studyflow.ui.theme.toFontFamily
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Interactive high-FPS circular timer dial supporting all 6 StudyFlow clock styles & 5 clock fonts.
 * Classic style uses a crisp matte dark dial face (no foggy blur), 4.5dp progress stroke
 * over a 3.5dp track, 60 radial ticks, and a slim finger-draggable knob (r=5.5dp) locked
 * tightly to the arc with zero lag during dragging in Focus and Break modes.
 */
@Composable
fun StudyFlowClockDial(
    clockStyle: ClockStyle,
    mode: TimerMode,
    totalSeconds: Int,
    displaySeconds: Int,
    isRunning: Boolean,
    isPaused: Boolean,
    canDrag: Boolean,
    onMinutesDragged: (Int) -> Unit,
    modifier: Modifier = Modifier,
    clockFont: ClockFont = ClockFont.SANS,
    dialSize: Dp = 276.dp,
    statusLabel: String = ""
) {
    val colors = LocalStudyFlowColors.current
    val density = LocalDensity.current

    val rawProgress = remember(mode, totalSeconds, displaySeconds) {
        if (mode == TimerMode.TIMER) {
            ((displaySeconds % 3600) / 3600f).coerceIn(0f, 1f)
        } else {
            val safeTotal = totalSeconds.coerceAtLeast(1)
            (displaySeconds.toFloat() / safeTotal.toFloat()).coerceIn(0f, 1f)
        }
    }

    var isDragging by remember { mutableStateOf(false) }

    // Smooth tween while ticking; instant zero-lag tracking while dragging knob
    val animatedProgress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = if (isDragging) tween(0) else tween(durationMillis = 220, easing = LinearEasing),
        label = "dialProgress"
    )

    val sandPulse = rememberInfiniteTransition(label = "sandFlow")
    val sandFlowOffset by sandPulse.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Restart),
        label = "sandOffset"
    )

    val ringStrokePx = with(density) { 4.5.dp.toPx() }
    val trackStrokePx = with(density) { 3.5.dp.toPx() }
    val knobRadiusPx = with(density) { 5.5.dp.toPx() }
    val knobHitRingPx = with(density) { 10.dp.toPx() }

    val handlePointerAngle: (Offset, Float, Float) -> Unit = { pos, cx, cy ->
        val angleRad = atan2(pos.y - cy, pos.x - cx)
        var degrees = Math.toDegrees(angleRad.toDouble()).toFloat() + 90f
        if (degrees < 0f) degrees += 360f
        val fraction = (degrees / 360f).coerceIn(0f, 1f)
        val minM = mode.minMinutes
        val maxM = mode.maxMinutes
        val chosen = (fraction * maxM).roundToInt().coerceIn(minM, maxM)
        onMinutesDragged(chosen)
    }

    val dialFaceColor = if (colors.isLight) Color(0xFFF8FAFC) else Color(0xFF0E131E)
    val trackColor = if (colors.isLight) Color(0x220F172A) else Color(0x24FFFFFF)
    val majorTickColor = if (colors.isLight) Color(0x660F172A) else Color(0x70FFFFFF)
    val minorTickColor = if (colors.isLight) Color(0x260F172A) else Color(0x28FFFFFF)

    Box(
        modifier = modifier
            .size(dialSize)
            .pointerInput(canDrag, mode) {
                if (!canDrag) return@pointerInput
                detectTapGestures { offset ->
                    handlePointerAngle(offset, size.width / 2f, size.height / 2f)
                }
            }
            .pointerInput(canDrag, mode) {
                if (!canDrag) return@pointerInput
                detectDragGestures(
                    onDragStart = { offset ->
                        isDragging = true
                        handlePointerAngle(offset, size.width / 2f, size.height / 2f)
                    },
                    onDragEnd = { isDragging = false },
                    onDragCancel = { isDragging = false },
                    onDrag = { change, _ ->
                        change.consume()
                        handlePointerAngle(change.position, size.width / 2f, size.height / 2f)
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h / 2f
            val outerPad = knobHitRingPx + 6f
            val radius = (minOf(w, h) / 2f) - outerPad
            val arcTopLeft = Offset(cx - radius, cy - radius)
            val arcSize = Size(radius * 2f, radius * 2f)
            val sweep = animatedProgress * 360f
            val knobAngleRad = ((sweep - 90f) * PI / 180.0)
            val knobX = cx + (radius * cos(knobAngleRad)).toFloat()
            val knobY = cy + (radius * sin(knobAngleRad)).toFloat()

            // Sharp matte dark dial face (NO blurry glow/fog on Classic)
            if (clockStyle == ClockStyle.CLASSIC || clockStyle == ClockStyle.NEON_GLOW || clockStyle == ClockStyle.MINIMAL) {
                drawCircle(
                    color = dialFaceColor,
                    radius = radius - 10f,
                    center = Offset(cx, cy)
                )
                drawCircle(
                    color = colors.border,
                    radius = radius - 10f,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.2f)
                )
            }

            // Neon Glow subtle ring sheen (crisp thin double stroke, never foggy blur)
            if (clockStyle == ClockStyle.NEON_GLOW) {
                drawArc(
                    color = colors.accent.copy(alpha = 0.24f),
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = ringStrokePx + 6f, cap = StrokeCap.Round)
                )
            }

            // 60 crisp radial tick marks on Classic dial
            if (clockStyle == ClockStyle.CLASSIC) {
                for (i in 0 until 60) {
                    val isMajor = i % 5 == 0
                    val rad = ((i * 6f - 90f) * PI / 180.0)
                    val tickOuter = radius - 15f
                    val tickInner = if (isMajor) tickOuter - 12f else tickOuter - 6f
                    drawLine(
                        color = if (isMajor) majorTickColor else minorTickColor,
                        start = Offset(
                            cx + (tickInner * cos(rad)).toFloat(),
                            cy + (tickInner * sin(rad)).toFloat()
                        ),
                        end = Offset(
                            cx + (tickOuter * cos(rad)).toFloat(),
                            cy + (tickOuter * sin(rad)).toFloat()
                        ),
                        strokeWidth = if (isMajor) 2.2f else 1.2f,
                        cap = StrokeCap.Round
                    )
                }
            }

            // Hourglass interior visualization
            if (clockStyle == ClockStyle.HOURGLASS) {
                val hgW = radius * 0.62f
                val hgH = radius * 0.85f
                val topY = cy - hgH / 2f
                val botY = cy + hgH / 2f
                val topPath = Path().apply {
                    moveTo(cx - hgW / 2f, topY)
                    lineTo(cx + hgW / 2f, topY)
                    lineTo(cx, cy)
                    close()
                }
                val botPath = Path().apply {
                    moveTo(cx, cy)
                    lineTo(cx + hgW / 2f, botY)
                    lineTo(cx - hgW / 2f, botY)
                    close()
                }
                val fillTop = animatedProgress.coerceIn(0f, 1f)
                val fillBot = (1f - fillTop).coerceIn(0f, 1f)
                drawPath(topPath, color = colors.accent.copy(alpha = 0.10f + 0.35f * fillTop))
                drawPath(botPath, color = colors.accentSecondary.copy(alpha = 0.10f + 0.35f * fillBot))
                drawPath(topPath, color = colors.border, style = Stroke(2.2f))
                drawPath(botPath, color = colors.border, style = Stroke(2.2f))
                if (isRunning) {
                    val dropY = cy + (botY - cy) * sandFlowOffset
                    drawCircle(colors.accent, radius = 3f, center = Offset(cx, dropY))
                }
            }

            // Planet Orbit ring decoration
            if (clockStyle == ClockStyle.PLANET) {
                drawCircle(
                    color = colors.accentSecondary.copy(alpha = 0.18f),
                    radius = radius * 0.68f,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.6f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(colors.accentSecondary, colors.accent),
                        center = Offset(cx, cy),
                        radius = radius * 0.24f
                    ),
                    radius = radius * 0.18f,
                    center = Offset(cx, cy)
                )
            }

            // Thin outer track (3.5dp)
            drawCircle(
                color = trackColor,
                radius = radius,
                center = Offset(cx, cy),
                style = Stroke(
                    width = if (clockStyle == ClockStyle.MINIMAL) 2.2f else trackStrokePx
                )
            )

            // Crisp outer progress arc (4.5dp)
            if (sweep > 0.4f) {
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(colors.accent, colors.accentSecondary, colors.accent),
                        center = Offset(cx, cy)
                    ),
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(
                        width = if (clockStyle == ClockStyle.MINIMAL) 3.dp.toPx() else ringStrokePx,
                        cap = StrokeCap.Round
                    )
                )
            }

            // Slim finger-draggable handle knob (r=5.5dp) tightly locked to progress arc
            if (canDrag) {
                if (isDragging) {
                    drawCircle(
                        color = colors.accent.copy(alpha = 0.26f),
                        radius = knobRadiusPx * 1.9f,
                        center = Offset(knobX, knobY)
                    )
                }
                drawCircle(
                    color = Color.White,
                    radius = knobRadiusPx,
                    center = Offset(knobX, knobY)
                )
                drawCircle(
                    color = colors.accent,
                    radius = knobRadiusPx,
                    center = Offset(knobX, knobY),
                    style = Stroke(width = 2.4f)
                )
            } else if (clockStyle == ClockStyle.PLANET) {
                drawCircle(
                    color = colors.accentSecondary,
                    radius = 7.dp.toPx(),
                    center = Offset(knobX, knobY)
                )
            }

            // Optional matte frame accent on Flip Clock mode (outer arc still works smoothly)
            if (clockStyle == ClockStyle.FLIP) {
                drawRoundRect(
                    color = colors.surfaceVariant.copy(alpha = 0.35f),
                    topLeft = Offset(cx - radius * 0.68f, cy - 36.dp.toPx()),
                    size = Size(radius * 1.36f, 72.dp.toPx()),
                    cornerRadius = CornerRadius(14.dp.toPx())
                )
            }
        }

        // Crisp center digital readout
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (clockStyle == ClockStyle.FLIP) {
                val formatted = TimerService.formatMmSs(displaySeconds)
                val parts = formatted.split(":")
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    parts.forEachIndexed { idx, seg ->
                        Box(
                            modifier = Modifier
                                .background(
                                    color = if (colors.isLight) Color(0xFFE2E8F0) else Color(0xFF141B2D),
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .border(1.dp, colors.border, RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = seg,
                                color = colors.textPrimary,
                                fontSize = if (parts.size == 3) 26.sp else 36.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = clockFont.toFontFamily()
                            )
                        }
                        if (idx < parts.lastIndex) {
                            Text(":", color = colors.accent, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else {
                Text(
                    text = TimerService.formatMmSs(displaySeconds),
                    color = colors.textPrimary,
                    fontSize = if (displaySeconds >= 3600) 38.sp else 46.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = clockFont.toFontFamily(),
                    letterSpacing = (-1).sp
                )
            }
            val caption = when {
                statusLabel.isNotBlank() -> statusLabel
                isRunning -> if (mode == TimerMode.BREAK) "Taking a breather" else "Deep focus"
                isPaused -> "Paused"
                mode == TimerMode.TIMER -> "Count-up • min 10m"
                canDrag -> "Drag ring to adjust"
                else -> mode.label
            }
            Text(
                text = caption,
                color = colors.textMuted,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
    }
}
