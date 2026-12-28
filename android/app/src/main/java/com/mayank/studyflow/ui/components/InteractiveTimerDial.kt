package com.mayank.studyflow.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mayank.studyflow.data.ClockFont
import com.mayank.studyflow.data.ClockStyle
import com.mayank.studyflow.data.TimerMode
import com.mayank.studyflow.data.TimerUiState
import com.mayank.studyflow.ui.theme.LocalAnimationsActive
import com.mayank.studyflow.ui.theme.LocalAppStrings
import com.mayank.studyflow.ui.theme.LocalHapticsHelper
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
    onDoubleTap: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = StudyFlowTheme.colors
    val haptics = LocalHapticsHelper.current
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
    val isNonCircleClock = timer.clockStyle == ClockStyle.FLIP_CARD ||
        timer.clockStyle == ClockStyle.SPLIT_DIGIT ||
        timer.clockStyle == ClockStyle.HOURGLASS_SAND ||
        timer.clockStyle == ClockStyle.LIQUID_MONOLITH ||
        timer.clockStyle == ClockStyle.SOLAR_HORIZON

    val needsLoop = LocalAnimationsActive.current && (
        timer.isRunning ||
            timer.clockStyle == ClockStyle.SOFT_HALO ||
            timer.clockStyle == ClockStyle.NEO_GLASS ||
            timer.clockStyle == ClockStyle.LIQUID_MONOLITH
        )

    val animPhaseState: androidx.compose.runtime.State<Float>
    val pulseState: androidx.compose.runtime.State<Float>
    if (needsLoop) {
        val infiniteTransition = rememberInfiniteTransition(label = "dialAnim")
        animPhaseState = infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 4_400, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "dialPhase"
        )
        pulseState = infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2_600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "dialPulse"
        )
    } else {
        animPhaseState = rememberUpdatedState(0f)
        pulseState = rememberUpdatedState(0.5f)
    }

    // Angle representing either elapsed progress (running/paused/count-up) or selected duration (idle drag)
    val arcFraction = if (timer.isRunning || timer.isPaused || timer.mode == TimerMode.COUNT_UP) {
        timer.progress.coerceIn(0f, 1f)
    } else {
        (timer.activeTargetMinutes.toFloat() / maxMinutes.toFloat()).coerceIn(0.01f, 1f)
    }

    val accentA = subjectColor ?: colors.accentStart
    val accentB = when (timer.clockStyle) {
        ClockStyle.NEO_GLASS -> Color(0xFF38BDF8)
        ClockStyle.HOURGLASS_SAND -> Color(0xFFF59E0B)
        ClockStyle.LIQUID_MONOLITH -> Color(0xFF22D3EE)
        ClockStyle.SOLAR_HORIZON -> Color(0xFFFB923C)
        ClockStyle.SOFT_HALO -> colors.accentMid
        ClockStyle.SWISS_BOLD -> colors.accentStart
        else -> colors.accentEnd
    }

    val strings = LocalAppStrings.current
    val statusText = when {
        timer.isRunning && timer.mode == TimerMode.BREAK -> strings.dialHintBreak
        timer.isRunning && timer.mode == TimerMode.COUNT_UP -> strings.dialHintCountUp
        timer.isRunning -> strings.dialHintRunning
        timer.isPaused -> strings.dialHintPaused
        timer.mode == TimerMode.BREAK -> strings.dialHintBreak
        timer.mode == TimerMode.COUNT_UP -> strings.dialHintCountUp
        else -> strings.dialHintIdle
    }

    val latestClockStyle by rememberUpdatedState(timer.clockStyle)
    val latestTargetMinutes by rememberUpdatedState(timer.activeTargetMinutes)
    val dragModifier = Modifier
        .pointerInput(Unit) {
            var prevAngleDeg = 0f
            var accumulatedDeg = 0f
            detectDragGestures(
                onDragStart = { offset ->
                    if (!latestCanDrag) return@detectDragGestures
                    val style = latestClockStyle
                    if (style == ClockStyle.SOLAR_HORIZON) {
                        val frac = ((offset.x / size.width.toFloat())).coerceIn(0f, 1f)
                        val mins = (frac * latestMaxMinutes).roundToInt().coerceIn(minMinutes, latestMaxMinutes)
                        lastHapticMin = mins
                        latestOnChange(mins, false)
                        return@detectDragGestures
                    } else if (style == ClockStyle.LIQUID_MONOLITH || style == ClockStyle.HOURGLASS_SAND) {
                        val frac = (1f - (offset.y / size.height.toFloat())).coerceIn(0f, 1f)
                        val mins = (frac * latestMaxMinutes).roundToInt().coerceIn(minMinutes, latestMaxMinutes)
                        lastHapticMin = mins
                        latestOnChange(mins, false)
                        return@detectDragGestures
                    }
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val touchDeg = offsetToAngleDeg(offset, cx, cy)
                    val curDeg = ((latestTargetMinutes.toFloat() / latestMaxMinutes.toFloat()) * 360f).coerceIn(0f, 360f)
                    prevAngleDeg = touchDeg
                    // Avoid accidental jump across 12 o'clock on touch-down; start from nearest arc angle when near ends
                    accumulatedDeg = if (curDeg > 330f && touchDeg < 30f) 360f
                    else if (curDeg < 30f && touchDeg > 330f) 0f
                    else touchDeg.coerceIn(0f, 360f)
                    val mins = angleDegToMinutes(accumulatedDeg, minMinutes, latestMaxMinutes)
                    lastHapticMin = mins
                    latestOnChange(mins, false)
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
                    val style = latestClockStyle
                    if (style == ClockStyle.SOLAR_HORIZON) {
                        val frac = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                        val mins = (frac * latestMaxMinutes).roundToInt().coerceIn(minMinutes, latestMaxMinutes)
                        if (mins != lastHapticMin) {
                            lastHapticMin = mins
                            latestOnChange(mins, false)
                        }
                        return@detectDragGestures
                    } else if (style == ClockStyle.LIQUID_MONOLITH || style == ClockStyle.HOURGLASS_SAND) {
                        val frac = (1f - (change.position.y / size.height.toFloat())).coerceIn(0f, 1f)
                        val mins = (frac * latestMaxMinutes).roundToInt().coerceIn(minMinutes, latestMaxMinutes)
                        if (mins != lastHapticMin) {
                            lastHapticMin = mins
                            latestOnChange(mins, false)
                        }
                        return@detectDragGestures
                    }
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val currAngleDeg = offsetToAngleDeg(change.position, cx, cy)
                    // Signed shortest angular delta (-180..+180) prevents wrapping across 12 o'clock
                    var delta = currAngleDeg - prevAngleDeg
                    if (delta > 180f) delta -= 360f
                    if (delta < -180f) delta += 360f
                    prevAngleDeg = currAngleDeg

                    val nextAccum = (accumulatedDeg + delta).coerceIn(0f, 360f)
                    accumulatedDeg = nextAccum

                    val mins = angleDegToMinutes(accumulatedDeg, minMinutes, latestMaxMinutes)
                    if (mins != lastHapticMin) {
                        lastHapticMin = mins
                        latestOnChange(mins, false)
                    }
                }
            )
        }
        .pointerInput(Unit) {
            detectTapGestures { offset ->
                if (!latestCanDrag) return@detectTapGestures
                val style = latestClockStyle
                if (style == ClockStyle.SOLAR_HORIZON) {
                    val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                    val mins = (frac * latestMaxMinutes).roundToInt().coerceIn(minMinutes, latestMaxMinutes)
                    lastHapticMin = mins
                    haptics.tick()
                    latestOnChange(mins, true)
                    return@detectTapGestures
                } else if (style == ClockStyle.LIQUID_MONOLITH || style == ClockStyle.HOURGLASS_SAND) {
                    val frac = (1f - (offset.y / size.height.toFloat())).coerceIn(0f, 1f)
                    val mins = (frac * latestMaxMinutes).roundToInt().coerceIn(minMinutes, latestMaxMinutes)
                    lastHapticMin = mins
                    haptics.tick()
                    latestOnChange(mins, true)
                    return@detectTapGestures
                }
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
                    haptics.tick()
                    latestOnChange(mins, true)
                }
            }
        }

    val latestOnDoubleTap by rememberUpdatedState(onDoubleTap)
    val doubleTapModifier = if (onDoubleTap != null && !isFullscreen) {
        Modifier.pointerInput(Unit) {
            detectTapGestures(
                onDoubleTap = {
                    haptics.confirm()
                    latestOnDoubleTap?.invoke()
                }
            )
        }
    } else Modifier

    Box(
        modifier = modifier
            .size(dialSize)
            .then(doubleTapModifier)
            .then(if (canDrag) dragModifier else Modifier),
        contentAlignment = Alignment.Center
    ) {
        // Living sound-synced halo wave & 25% / 50% / 75% milestone sparks around outer circular ring
        if (!isNonCircleClock && (timer.isRunning || (timer.isPaused && timer.progress > 0f))) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val cx = w / 2f
                val cy = h / 2f
                val ringR = minOf(w, h) * 0.455f
                val p = pulseState.value
                val phase = animPhaseState.value

                if (timer.isRunning) {
                    val soundActive = !timer.soundMuted && timer.ambientSound != com.mayank.studyflow.data.AmbientSound.OFF
                    val haloAlpha = when (timer.ambientSound) {
                        com.mayank.studyflow.data.AmbientSound.RAIN,
                        com.mayank.studyflow.data.AmbientSound.FOREST_WIND -> if (soundActive) 0.24f else 0.12f
                        com.mayank.studyflow.data.AmbientSound.WHITE_NOISE,
                        com.mayank.studyflow.data.AmbientSound.LOFI_HUM,
                        com.mayank.studyflow.data.AmbientSound.CAFE_BROWN -> if (soundActive) 0.20f else 0.12f
                        com.mayank.studyflow.data.AmbientSound.OFF -> 0.10f
                    }
                    val waveExpand = when (timer.ambientSound) {
                        com.mayank.studyflow.data.AmbientSound.RAIN,
                        com.mayank.studyflow.data.AmbientSound.FOREST_WIND -> 14.dp.toPx() * p
                        else -> 7.dp.toPx() * p
                    }
                    drawCircle(
                        color = accentA.copy(alpha = haloAlpha * (1f - p * 0.55f)),
                        radius = ringR + waveExpand,
                        center = Offset(cx, cy),
                        style = Stroke(width = 2.dp.toPx())
                    )
                    if (soundActive) {
                        drawCircle(
                            color = accentB.copy(alpha = haloAlpha * 0.6f * p),
                            radius = ringR + (18.dp.toPx() * ((phase + 0.5f) % 1f)),
                            center = Offset(cx, cy),
                            style = Stroke(width = 1.2.dp.toPx())
                        )
                    }
                }

                // 25% / 50% / 75% Milestone Sparks along the outer perimeter
                val milestones = listOf(0.25f, 0.50f, 0.75f)
                milestones.forEach { m ->
                    val reached = arcFraction >= m
                    val baseAngleDeg = -90f + 360f * m
                    val rad = Math.toRadians(baseAngleDeg.toDouble())
                    val sx = cx + ringR * kotlin.math.cos(rad).toFloat()
                    val sy = cy + ringR * kotlin.math.sin(rad).toFloat()
                    if (reached) {
                        drawCircle(
                            color = accentA.copy(alpha = 0.42f + 0.25f * p),
                            radius = 5.5.dp.toPx(),
                            center = Offset(sx, sy)
                        )
                        drawCircle(
                            color = Color.White,
                            radius = 2.3.dp.toPx(),
                            center = Offset(sx, sy)
                        )
                    } else {
                        drawCircle(
                            color = colors.textMuted.copy(alpha = 0.28f),
                            radius = 2.dp.toPx(),
                            center = Offset(sx, sy)
                        )
                    }
                }
            }
        }
        when (timer.clockStyle) {
            ClockStyle.FLIP_CARD, ClockStyle.SPLIT_DIGIT -> {
                FlipClockStyleView(
                    timer = timer,
                    accentA = accentA,
                    accentB = accentB,
                    arcFraction = arcFraction,
                    statusText = statusText,
                    subjectName = subjectName,
                    isFullscreen = isFullscreen,
                    isStudioSplit = timer.clockStyle == ClockStyle.SPLIT_DIGIT
                )
            }
            ClockStyle.HOURGLASS_SAND -> {
                HourglassSandClockView(
                    timer = timer,
                    accentA = accentA,
                    accentB = accentB,
                    arcFraction = arcFraction,
                    statusText = statusText,
                    subjectName = subjectName,
                    dialSize = dialSize,
                    isFullscreen = isFullscreen,
                    phaseState = animPhaseState,
                    pulseState = pulseState
                )
            }
            ClockStyle.LIQUID_MONOLITH -> {
                LiquidMonolithClockView(
                    timer = timer,
                    accentA = accentA,
                    accentB = accentB,
                    arcFraction = arcFraction,
                    statusText = statusText,
                    subjectName = subjectName,
                    dialSize = dialSize,
                    isFullscreen = isFullscreen,
                    phaseState = animPhaseState,
                    pulseState = pulseState
                )
            }
            ClockStyle.SOLAR_HORIZON -> {
                SolarHorizonClockView(
                    timer = timer,
                    accentA = accentA,
                    accentB = accentB,
                    arcFraction = arcFraction,
                    statusText = statusText,
                    subjectName = subjectName,
                    dialSize = dialSize,
                    isFullscreen = isFullscreen,
                    pulseState = pulseState
                )
            }
            else -> {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val cx = w / 2f
                val cy = h / 2f
                val radius = size.minDimension * 0.43f
                val pulse = if (needsLoop) pulseState.value else 0.5f

                val trackStroke = if (isFullscreen) 12.dp.toPx() else 10.dp.toPx()
                val progressStroke = if (isFullscreen) 12.dp.toPx() else 10.dp.toPx()
                val themeTrackColor = if (colors.isDark) {
                    Color.White.copy(alpha = 0.16f)
                } else {
                    Color(0xFF0F172A).copy(alpha = 0.11f)
                }

                when (timer.clockStyle) {
                    ClockStyle.RADIAL_ARC -> {
                        drawClassicRing(
                            cx = cx,
                            cy = cy,
                            radius = radius,
                            arcFraction = arcFraction,
                            trackColor = themeTrackColor,
                            accentA = accentA,
                            accentB = accentB,
                            trackStroke = trackStroke,
                            progressStroke = progressStroke,
                            showKnob = canDrag || timer.isRunning
                        )
                    }

                    ClockStyle.NEO_GLASS -> {
                        drawNeonGlowRing(
                            cx = cx,
                            cy = cy,
                            radius = radius,
                            arcFraction = arcFraction,
                            trackColor = themeTrackColor,
                            accentA = accentB,
                            accentB = accentA,
                            trackStroke = trackStroke,
                            progressStroke = progressStroke,
                            pulse = pulse
                        )
                    }

                    ClockStyle.SWISS_BOLD -> {
                        drawMinimalRing(
                            cx = cx,
                            cy = cy,
                            radius = radius,
                            arcFraction = arcFraction,
                            trackColor = themeTrackColor,
                            accentA = accentA,
                            accentB = accentB,
                            trackStroke = trackStroke * 1.08f,
                            progressStroke = progressStroke * 1.08f,
                            showKnob = canDrag || timer.isRunning
                        )
                    }

                    ClockStyle.SOFT_HALO -> {
                        drawBreathingPulse(
                            cx = cx,
                            cy = cy,
                            radius = radius,
                            arcFraction = arcFraction,
                            pulse = pulse,
                            trackColor = themeTrackColor,
                            accentA = accentA,
                            accentB = accentB,
                            progressStroke = progressStroke
                        )
                    }

                    ClockStyle.FLIP_CARD,
                    ClockStyle.SPLIT_DIGIT,
                    ClockStyle.HOURGLASS_SAND,
                    ClockStyle.LIQUID_MONOLITH,
                    ClockStyle.SOLAR_HORIZON -> Unit
                }
            }

            // Center readout (crisp spring-animated tabular numerals in both light and dark modes)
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

                val isBoldDial = timer.clockStyle == ClockStyle.SWISS_BOLD
                Text(
                    text = timer.formattedClock,
                    style = timer.clockFont.toClockTextStyle(
                        fontSize = if (isFullscreen) 60.sp else if (isBoldDial) 52.sp else 48.sp,
                        color = colors.textPrimary
                    ).copy(
                        fontWeight = if (isBoldDial) FontWeight.Black else FontWeight.Bold
                    ),
                    maxLines = 1
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = statusText,
                    color = colors.textSecondary,
                    fontSize = if (isFullscreen) 13.sp else 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1
                )
            }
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
    isFullscreen: Boolean,
    isStudioSplit: Boolean = false
) {
    val colors = StudyFlowTheme.colors
    val isDarkSurface = colors.isDark
    val display = timer.formattedClock
    val parts = display.split(":")
    val cardBgTop = when {
        isStudioSplit && isDarkSurface -> Color(0xFF1A1D28)
        isStudioSplit -> Color(0xFFFFFFFF)
        isDarkSurface -> Color(0xFF172136)
        else -> Color(0xFFFFFFFF)
    }
    val cardBgBottom = when {
        isStudioSplit && isDarkSurface -> Color(0xFF11131B)
        isStudioSplit -> Color(0xFFF3F4F6)
        isDarkSurface -> Color(0xFF0E1525)
        else -> Color(0xFFFFF5F7)
    }
    val borderColor = when {
        isStudioSplit -> accentA.copy(alpha = if (isDarkSurface) 0.42f else 0.28f)
        isDarkSurface -> Color.White.copy(alpha = 0.24f)
        else -> colors.cardBorder
    }
    val textColor = colors.textPrimary
    val tileSize = if (isFullscreen) 84.dp else 70.dp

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
            horizontalArrangement = Arrangement.spacedBy(if (isStudioSplit) 10.dp else 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            parts.forEachIndexed { idx, part ->
                val cornerShape = RoundedCornerShape(if (isStudioSplit) 20.dp else 16.dp)
                Box(
                    modifier = Modifier
                        .size(width = tileSize + if (isStudioSplit) 6.dp else 0.dp, height = tileSize + 14.dp)
                        .clip(cornerShape)
                        .background(Brush.verticalGradient(listOf(cardBgTop, cardBgBottom)))
                        .border(if (isStudioSplit) 1.6.dp else 1.4.dp, borderColor, cornerShape),
                    contentAlignment = Alignment.Center
                ) {
                    // Spring digit transition for tactile mechanical feel
                    AnimatedContent(
                        targetState = part,
                        transitionSpec = {
                            (fadeIn(tween(150)) +
                                slideInVertically(
                                    animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow)
                                ) { -it / 3 }) togetherWith
                                (fadeOut(tween(120)) +
                                    slideOutVertically(tween(150)) { it / 3 })
                        },
                        label = "flipTile_$idx"
                    ) { digit ->
                        Text(
                            text = digit,
                            style = timer.clockFont.toClockTextStyle(
                                fontSize = if (isFullscreen) 44.sp else 36.sp,
                                color = if (isStudioSplit && idx == 0) accentA else textColor
                            )
                        )
                    }
                    // Top gloss sheen
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height((tileSize + 14.dp) / 2f)
                            .align(Alignment.TopCenter)
                            .background(Color.White.copy(alpha = if (isDarkSurface) 0.08f else 0.35f))
                    )
                    if (!isStudioSplit) {
                        // Crisp center flip hinge line
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.dp)
                                .background(Color.Black.copy(alpha = if (isDarkSurface) 0.65f else 0.16f))
                        )
                    } else {
                        // Subtle bottom accent indicator bar on Studio Split-Digit
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.45f)
                                .height(3.dp)
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 0.dp)
                                .clip(RoundedCornerShape(50))
                                .background(if (idx == 0) accentA else accentB)
                        )
                    }
                }
                if (idx < parts.lastIndex) {
                    Text(
                        text = ":",
                        color = accentA,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Bold 8dp gradient progress bar under flip tiles
        Box(
            modifier = Modifier
                .width(if (isFullscreen) 232.dp else 196.dp)
                .height(8.dp)
                .clip(RoundedCornerShape(50))
                .background(if (isDarkSurface) Color.White.copy(alpha = 0.14f) else Color(0xFF0F172A).copy(alpha = 0.12f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(arcFraction.coerceIn(0f, 1f))
                    .height(8.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Brush.horizontalGradient(listOf(accentA, accentB)))
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = statusText,
            color = colors.textSecondary,
            fontSize = if (isFullscreen) 13.sp else 11.5.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

/**
 * Lightweight reusable mini Canvas preview for all 9 Clock Styles.
 * Accepts externally driven [phase] and [pulse] values so horizontal rows stay 60–120fps.
 */
@Composable
fun ClockStyleMiniPreview(
    style: ClockStyle,
    modifier: Modifier = Modifier,
    accentStart: Color = StudyFlowTheme.colors.accentStart,
    accentEnd: Color = StudyFlowTheme.colors.accentEnd,
    phase: Float = 0.28f,
    pulse: Float = 0.55f
) {
    val colors = StudyFlowTheme.colors
    val trackColor = if (colors.isDark) Color.White.copy(alpha = 0.18f) else Color(0xFF0F172A).copy(alpha = 0.16f)
    val accentB = when (style) {
        ClockStyle.NEO_GLASS -> Color(0xFF38BDF8)
        ClockStyle.HOURGLASS_SAND -> Color(0xFFF59E0B)
        ClockStyle.LIQUID_MONOLITH -> Color(0xFF22D3EE)
        ClockStyle.SOLAR_HORIZON -> Color(0xFFFB923C)
        ClockStyle.SOFT_HALO -> accentEnd
        else -> accentEnd
    }

    if (style == ClockStyle.FLIP_CARD || style == ClockStyle.SPLIT_DIGIT) {
        val isSplit = style == ClockStyle.SPLIT_DIGIT
        val tileBg = if (colors.isDark) Color(0xFF151F33) else Color(0xFFFFFFFF)
        val tileBorder = if (isSplit) accentStart.copy(alpha = 0.45f) else if (colors.isDark) Color.White.copy(alpha = 0.24f) else Color(0xFF0F172A).copy(alpha = 0.18f)
        Column(
            modifier = modifier,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf("25", "00").forEachIndexed { idx, part ->
                    Box(
                        modifier = Modifier
                            .size(width = 22.dp, height = 26.dp)
                            .clip(RoundedCornerShape(if (isSplit) 8.dp else 6.dp))
                            .background(tileBg)
                            .border(1.dp, tileBorder, RoundedCornerShape(if (isSplit) 8.dp else 6.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = part,
                            color = if (isSplit && idx == 0) accentStart else colors.textPrimary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                        if (!isSplit) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(0.8.dp)
                                    .background(Color.Black.copy(alpha = if (colors.isDark) 0.5f else 0.14f))
                            )
                        }
                    }
                    if (idx == 0) {
                        Text(
                            text = ":",
                            color = accentStart,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(5.dp))
            Box(
                modifier = Modifier
                    .width(42.dp)
                    .height(3.5.dp)
                    .clip(RoundedCornerShape(50))
                    .background(trackColor)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.68f)
                        .height(3.5.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Brush.horizontalGradient(listOf(accentStart, accentB)))
                )
            }
        }
        return
    }

    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val radius = size.minDimension * 0.40f
        val stroke = (size.minDimension * 0.095f).coerceIn(2.6.dp.toPx(), 4.5.dp.toPx())
        val previewArc = 0.68f

        when (style) {
            ClockStyle.RADIAL_ARC -> drawClassicRing(
                cx = cx,
                cy = cy,
                radius = radius,
                arcFraction = previewArc,
                trackColor = trackColor,
                accentA = accentStart,
                accentB = accentB,
                trackStroke = stroke,
                progressStroke = stroke,
                showKnob = true,
                mini = true
            )
            ClockStyle.NEO_GLASS -> drawNeonGlowRing(
                cx = cx,
                cy = cy,
                radius = radius,
                arcFraction = previewArc,
                trackColor = trackColor,
                accentA = accentB,
                accentB = accentStart,
                trackStroke = stroke,
                progressStroke = stroke,
                pulse = pulse,
                mini = true
            )
            ClockStyle.SWISS_BOLD -> drawMinimalRing(
                cx = cx,
                cy = cy,
                radius = radius,
                arcFraction = previewArc,
                trackColor = trackColor,
                accentA = accentStart,
                accentB = accentB,
                trackStroke = stroke * 0.95f,
                progressStroke = stroke * 0.95f,
                showKnob = true,
                mini = true
            )
            ClockStyle.SOFT_HALO -> drawBreathingPulse(
                cx = cx,
                cy = cy,
                radius = radius,
                arcFraction = previewArc,
                pulse = pulse,
                trackColor = trackColor,
                accentA = accentStart,
                accentB = accentB,
                progressStroke = stroke * 0.9f,
                mini = true
            )
            ClockStyle.HOURGLASS_SAND -> drawHourglassSand(
                w = size.width,
                h = size.height,
                topFill = 0.42f,
                bottomFill = 0.58f,
                isRunning = true,
                phase = phase,
                glassBorder = if (colors.isDark) Color.White.copy(alpha = 0.34f) else Color(0xFF0F172A).copy(alpha = 0.28f),
                capColor = if (colors.isDark) Color(0xFFCBD5E1) else Color(0xFF334155),
                sandTop = accentB,
                sandBottom = accentStart,
                mini = true
            )
            ClockStyle.LIQUID_MONOLITH -> drawLiquidMonolith(
                w = size.width,
                h = size.height,
                fillFraction = 0.62f,
                phase = phase,
                pulse = pulse,
                isDark = colors.isDark,
                accentA = accentStart,
                accentB = accentB,
                mini = true
            )
            ClockStyle.SOLAR_HORIZON -> drawSolarHorizonScene(
                w = size.width,
                h = size.height,
                progress = 0.60f,
                pulse = pulse,
                isDark = colors.isDark,
                accentA = accentStart,
                accentB = accentB,
                mini = true
            )
            ClockStyle.FLIP_CARD,
            ClockStyle.SPLIT_DIGIT -> Unit
        }
    }
}

/**
 * Unique non-circle clock 1: Sculpted architectural glass Sand Hourglass (850 XP).
 */
@Composable
private fun HourglassSandClockView(
    timer: TimerUiState,
    accentA: Color,
    accentB: Color,
    arcFraction: Float,
    statusText: String,
    subjectName: String?,
    dialSize: Dp,
    isFullscreen: Boolean,
    phaseState: androidx.compose.runtime.State<Float>,
    pulseState: androidx.compose.runtime.State<Float>
) {
    val colors = StudyFlowTheme.colors
    val isActiveRun = timer.isRunning || timer.isPaused || timer.mode == TimerMode.COUNT_UP
    val topFill = if (isActiveRun) (1f - arcFraction).coerceIn(0f, 1f) else arcFraction.coerceIn(0.06f, 1f)
    val bottomFill = if (isActiveRun) arcFraction.coerceIn(0f, 1f) else (1f - arcFraction).coerceIn(0f, 0.94f)
    val glassBorder = if (colors.isDark) Color.White.copy(alpha = 0.34f) else Color(0xFF0F172A).copy(alpha = 0.28f)
    val capColor = if (colors.isDark) Color(0xFFE2E8F0) else Color(0xFF1E293B)

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (!subjectName.isNullOrBlank()) {
            Text(
                text = subjectName,
                color = accentA,
                fontSize = if (isFullscreen) 13.sp else 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(6.dp))
        }

        Canvas(
            modifier = Modifier.size(
                width = dialSize * 0.56f,
                height = dialSize * if (isFullscreen) 0.58f else 0.54f
            )
        ) {
            drawHourglassSand(
                w = size.width,
                h = size.height,
                topFill = topFill,
                bottomFill = bottomFill,
                isRunning = timer.isRunning,
                phase = phaseState.value,
                glassBorder = glassBorder,
                capColor = capColor,
                sandTop = accentB,
                sandBottom = accentA,
                mini = false
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = timer.formattedClock,
            style = timer.clockFont.toClockTextStyle(
                fontSize = if (isFullscreen) 48.sp else 40.sp,
                color = colors.textPrimary
            ).copy(fontWeight = FontWeight.ExtraBold),
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = statusText,
            color = colors.textSecondary,
            fontSize = if (isFullscreen) 12.5.sp else 11.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1
        )
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawHourglassSand(
    w: Float,
    h: Float,
    topFill: Float,
    bottomFill: Float,
    isRunning: Boolean,
    phase: Float,
    glassBorder: Color,
    capColor: Color,
    sandTop: Color,
    sandBottom: Color,
    mini: Boolean
) {
    val cx = w / 2f
    val capH = if (mini) h * 0.085f else h * 0.072f
    val capW = w * 0.82f
    val bodyTop = capH * 1.15f
    val bodyBottom = h - capH * 1.15f
    val bodyH = (bodyBottom - bodyTop).coerceAtLeast(10f)
    val midY = bodyTop + bodyH / 2f
    val bulbHalfW = w * 0.34f
    val neckHalfW = (if (mini) w * 0.055f else w * 0.048f).coerceAtLeast(1.8f)

    // Side structural pillars
    val pillarXOffset = capW * 0.44f
    val pillarW = if (mini) 1.3.dp.toPx() else 2.2.dp.toPx()
    drawLine(
        color = capColor.copy(alpha = 0.28f),
        start = Offset(cx - pillarXOffset, bodyTop),
        end = Offset(cx - pillarXOffset, bodyBottom),
        strokeWidth = pillarW,
        cap = StrokeCap.Round
    )
    drawLine(
        color = capColor.copy(alpha = 0.28f),
        start = Offset(cx + pillarXOffset, bodyTop),
        end = Offset(cx + pillarXOffset, bodyBottom),
        strokeWidth = pillarW,
        cap = StrokeCap.Round
    )

    // Sculpted top & bottom glass bulb paths
    val topBulb = Path().apply {
        moveTo(cx - bulbHalfW, bodyTop)
        lineTo(cx + bulbHalfW, bodyTop)
        cubicTo(
            cx + bulbHalfW, midY - bodyH * 0.16f,
            cx + neckHalfW * 1.6f, midY - bodyH * 0.08f,
            cx + neckHalfW, midY
        )
        lineTo(cx - neckHalfW, midY)
        cubicTo(
            cx - neckHalfW * 1.6f, midY - bodyH * 0.08f,
            cx - bulbHalfW, midY - bodyH * 0.16f,
            cx - bulbHalfW, bodyTop
        )
        close()
    }
    val bottomBulb = Path().apply {
        moveTo(cx - neckHalfW, midY)
        lineTo(cx + neckHalfW, midY)
        cubicTo(
            cx + neckHalfW * 1.6f, midY + bodyH * 0.08f,
            cx + bulbHalfW, midY + bodyH * 0.16f,
            cx + bulbHalfW, bodyBottom
        )
        lineTo(cx - bulbHalfW, bodyBottom)
        cubicTo(
            cx - bulbHalfW, midY + bodyH * 0.16f,
            cx - neckHalfW * 1.6f, midY + bodyH * 0.08f,
            cx - neckHalfW, midY
        )
        close()
    }

    // Subtle glass tint fill
    drawPath(topBulb, color = glassBorder.copy(alpha = 0.16f))
    drawPath(bottomBulb, color = glassBorder.copy(alpha = 0.16f))

    // Top sand draining toward the neck
    val tf = topFill.coerceIn(0f, 1f)
    if (tf > 0.01f) {
        clipPath(topBulb) {
            val topSandSurface = midY - (bodyH * 0.46f * tf)
            val dip = if (isRunning) bodyH * 0.028f * tf else 0f
            val sandPath = Path().apply {
                moveTo(cx - bulbHalfW - 4f, topSandSurface)
                quadraticTo(cx, topSandSurface + dip, cx + bulbHalfW + 4f, topSandSurface)
                lineTo(cx + bulbHalfW + 4f, midY + 2f)
                lineTo(cx - bulbHalfW - 4f, midY + 2f)
                close()
            }
            drawPath(
                sandPath,
                brush = Brush.verticalGradient(
                    colors = listOf(sandTop.copy(alpha = 0.96f), sandBottom.copy(alpha = 0.92f)),
                    startY = topSandSurface,
                    endY = midY
                )
            )
        }
    }

    // Bottom accumulating sand mound
    val bf = bottomFill.coerceIn(0f, 1f)
    if (bf > 0.01f) {
        clipPath(bottomBulb) {
            val flatTop = bodyBottom - (bodyH * 0.45f * bf)
            val peakH = if (bf < 0.96f) bodyH * 0.075f * kotlin.math.sin(bf * PI.toFloat()) else 0f
            val pilePath = Path().apply {
                moveTo(cx - bulbHalfW - 4f, bodyBottom + 2f)
                lineTo(cx - bulbHalfW - 4f, flatTop + peakH * 0.35f)
                quadraticTo(cx, flatTop - peakH, cx + bulbHalfW + 4f, flatTop + peakH * 0.35f)
                lineTo(cx + bulbHalfW + 4f, bodyBottom + 2f)
                close()
            }
            drawPath(
                pilePath,
                brush = Brush.verticalGradient(
                    colors = listOf(sandBottom.copy(alpha = 0.95f), sandTop.copy(alpha = 0.88f)),
                    startY = flatTop - peakH,
                    endY = bodyBottom
                )
            )
        }
    }

    // Delicate falling sand stream while active
    if (isRunning && tf > 0.01f) {
        val streamEnd = (bodyBottom - (bodyH * 0.44f * bf)).coerceAtLeast(midY + 4f)
        val streamW = if (mini) 1.2.dp.toPx() else 2.2.dp.toPx()
        drawLine(
            brush = Brush.verticalGradient(listOf(sandTop, sandBottom), startY = midY, endY = streamEnd),
            start = Offset(cx, midY),
            end = Offset(cx, streamEnd),
            strokeWidth = streamW,
            cap = StrokeCap.Round
        )
        if (!mini) {
            for (i in 0 until 4) {
                val p = (phase * 2.2f + i * 0.25f) % 1f
                val gy = midY + (streamEnd - midY) * p
                val gx = cx + sin((i * 1.9f + p * 6f).toDouble()).toFloat() * 3.dp.toPx()
                drawCircle(color = sandTop.copy(alpha = 0.72f * (1f - p * 0.5f)), radius = 1.6.dp.toPx(), center = Offset(gx, gy))
            }
        }
    }

    // Crisp outer glass outlines & specular sheen
    val glassStroke = Stroke(width = if (mini) 1.2.dp.toPx() else 2.2.dp.toPx())
    drawPath(topBulb, color = glassBorder, style = glassStroke)
    drawPath(bottomBulb, color = glassBorder, style = glassStroke)
    if (!mini) {
        val sheen = Path().apply {
            moveTo(cx - bulbHalfW * 0.76f, bodyTop + bodyH * 0.07f)
            quadraticTo(cx - bulbHalfW * 0.66f, bodyTop + bodyH * 0.28f, cx - neckHalfW * 2.2f, midY - bodyH * 0.07f)
        }
        drawPath(sheen, color = Color.White.copy(alpha = 0.42f), style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round))
    }

    // Brushed top & bottom architectural caps
    val capRadius = CornerRadius(capH * 0.46f, capH * 0.46f)
    drawRoundRect(
        brush = Brush.horizontalGradient(listOf(capColor.copy(alpha = 0.75f), capColor, capColor.copy(alpha = 0.75f))),
        topLeft = Offset(cx - capW / 2f, 0f),
        size = Size(capW, capH),
        cornerRadius = capRadius
    )
    drawRoundRect(
        brush = Brush.horizontalGradient(listOf(capColor.copy(alpha = 0.75f), capColor, capColor.copy(alpha = 0.75f))),
        topLeft = Offset(cx - capW / 2f, h - capH),
        size = Size(capW, capH),
        cornerRadius = capRadius
    )
}

/**
 * Unique non-circle clock 2: Tall architectural glass Liquid Monolith capsule (1150 XP).
 */
@Composable
private fun LiquidMonolithClockView(
    timer: TimerUiState,
    accentA: Color,
    accentB: Color,
    arcFraction: Float,
    statusText: String,
    subjectName: String?,
    dialSize: Dp,
    isFullscreen: Boolean,
    phaseState: androidx.compose.runtime.State<Float>,
    pulseState: androidx.compose.runtime.State<Float>
) {
    val colors = StudyFlowTheme.colors
    val pct = (arcFraction * 100f).roundToInt().coerceIn(0, 100)
    val tankW = dialSize * if (isFullscreen) 0.60f else 0.62f
    val tankH = dialSize * if (isFullscreen) 0.84f else 0.82f

    Box(
        modifier = Modifier.size(width = tankW, height = tankH),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawLiquidMonolith(
                w = size.width,
                h = size.height,
                fillFraction = arcFraction.coerceIn(0.05f, 1f),
                phase = phaseState.value,
                pulse = pulseState.value,
                isDark = colors.isDark,
                accentA = accentA,
                accentB = accentB,
                mini = false
            )
        }

        // Top mini % level chip inside tank
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 14.dp)
                .clip(RoundedCornerShape(50))
                .background(if (colors.isDark) Color.Black.copy(alpha = 0.34f) else Color.White.copy(alpha = 0.72f))
                .padding(horizontal = 10.dp, vertical = 3.dp)
        ) {
            Text(
                text = "$pct%",
                color = colors.textPrimary,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }

        // Frosted high-contrast editorial readout floating inside the monolith
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .padding(horizontal = 10.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(
                    if (colors.isDark) Color(0xFF0A0F1C).copy(alpha = 0.56f)
                    else Color.White.copy(alpha = 0.78f)
                )
                .border(
                    1.dp,
                    if (colors.isDark) Color.White.copy(alpha = 0.16f) else Color(0xFF0F172A).copy(alpha = 0.10f),
                    RoundedCornerShape(18.dp)
                )
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            if (!subjectName.isNullOrBlank()) {
                Text(
                    text = subjectName,
                    color = accentA,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
            }
            Text(
                text = timer.formattedClock,
                style = timer.clockFont.toClockTextStyle(
                    fontSize = if (isFullscreen) 42.sp else 35.sp,
                    color = colors.textPrimary
                ).copy(fontWeight = FontWeight.Black),
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = statusText,
                color = colors.textSecondary,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawLiquidMonolith(
    w: Float,
    h: Float,
    fillFraction: Float,
    phase: Float,
    pulse: Float,
    isDark: Boolean,
    accentA: Color,
    accentB: Color,
    mini: Boolean
) {
    val pad = if (mini) w * 0.18f else 2.dp.toPx()
    val tankLeft = pad
    val tankTop = if (mini) h * 0.06f else 2.dp.toPx()
    val tankW = (w - pad * 2f).coerceAtLeast(10f)
    val tankH = (h - tankTop * 2f).coerceAtLeast(10f)
    val corner = if (mini) tankW * 0.36f else 32.dp.toPx()

    val tankPath = Path().apply {
        addRoundRect(
            androidx.compose.ui.geometry.RoundRect(
                left = tankLeft,
                top = tankTop,
                right = tankLeft + tankW,
                bottom = tankTop + tankH,
                cornerRadius = CornerRadius(corner, corner)
            )
        )
    }

    // Translucent glass vessel backdrop
    drawPath(
        tankPath,
        brush = Brush.verticalGradient(
            if (isDark) listOf(Color.White.copy(alpha = 0.08f), Color.White.copy(alpha = 0.03f))
            else listOf(Color(0xFF0F172A).copy(alpha = 0.06f), Color(0xFF0F172A).copy(alpha = 0.02f))
        )
    )

    clipPath(tankPath) {
        val levelY = tankTop + tankH * (1f - fillFraction.coerceIn(0f, 1f))
        val amp = if (mini) 2.2.dp.toPx() else 6.5.dp.toPx()
        val shift = phase * 2f * PI.toFloat()
        val step = if (mini) 3f else 8f

        // Rear translucent wave
        val backWave = Path().apply {
            moveTo(tankLeft, tankTop + tankH + 2f)
            lineTo(tankLeft, levelY)
            var x = tankLeft
            while (x <= tankLeft + tankW + step) {
                val t = ((x - tankLeft) / tankW) * 2f * PI.toFloat()
                lineTo(x, levelY + sin(t + shift + 1.5f) * amp)
                x += step
            }
            lineTo(tankLeft + tankW, tankTop + tankH + 2f)
            close()
        }
        drawPath(backWave, color = accentB.copy(alpha = 0.38f))

        // Front vibrant liquid body
        val frontWave = Path().apply {
            moveTo(tankLeft, tankTop + tankH + 2f)
            lineTo(tankLeft, levelY)
            var x = tankLeft
            while (x <= tankLeft + tankW + step) {
                val t = ((x - tankLeft) / tankW) * 2f * PI.toFloat()
                lineTo(x, levelY + sin(t * 1.1f - shift) * (amp * 0.78f))
                x += step
            }
            lineTo(tankLeft + tankW, tankTop + tankH + 2f)
            close()
        }
        drawPath(
            frontWave,
            brush = Brush.verticalGradient(
                colors = listOf(accentA.copy(alpha = 0.86f), accentB.copy(alpha = 0.72f)),
                startY = levelY,
                endY = tankTop + tankH
            )
        )

        // Bright meniscus crest line along liquid surface
        val crest = Path().apply {
            var x = tankLeft
            var first = true
            while (x <= tankLeft + tankW + step) {
                val t = ((x - tankLeft) / tankW) * 2f * PI.toFloat()
                val y = levelY + sin(t * 1.1f - shift) * (amp * 0.78f)
                if (first) {
                    moveTo(x, y)
                    first = false
                } else {
                    lineTo(x, y)
                }
                x += step
            }
        }
        drawPath(
            crest,
            color = Color.White.copy(alpha = 0.55f + 0.15f * pulse),
            style = Stroke(width = if (mini) 1.dp.toPx() else 2.2.dp.toPx(), cap = StrokeCap.Round)
        )

        // Subtle rising micro-bubbles inside tank
        val count = if (mini) 2 else 6
        for (i in 0 until count) {
            val bp = (phase * (0.65f + (i % 3) * 0.15f) + i * 0.21f) % 1f
            val bx = tankLeft + tankW * (0.18f + ((i * 37) % 64) / 100f)
            val by = (tankTop + tankH) - (tankH * fillFraction * bp)
            if (by > levelY + 4f) {
                drawCircle(
                    color = Color.White.copy(alpha = 0.36f * (1f - bp * 0.45f)),
                    radius = (if (mini) 1.3.dp else (1.8f + (i % 3) * 1.1f).dp).toPx(),
                    center = Offset(bx, by)
                )
            }
        }

        // Precision measurement ticks on the left inner edge
        val ticks = if (mini) 3 else 7
        for (i in 1..ticks) {
            val frac = i.toFloat() / (ticks + 1).toFloat()
            val ty = tankTop + tankH * (1f - frac)
            val isMajor = !mini && (i == 2 || i == 4 || i == 6)
            drawLine(
                color = if (isDark) Color.White.copy(alpha = if (isMajor) 0.55f else 0.24f)
                else Color(0xFF0F172A).copy(alpha = if (isMajor) 0.45f else 0.18f),
                start = Offset(tankLeft + if (mini) 2.dp.toPx() else 7.dp.toPx(), ty),
                end = Offset(tankLeft + if (mini) 5.dp.toPx() else if (isMajor) 20.dp.toPx() else 13.dp.toPx(), ty),
                strokeWidth = if (isMajor) 1.8.dp.toPx() else 1.1.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        // Vertical specular glass streak
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color.White.copy(alpha = if (isDark) 0.22f else 0.48f), Color.Transparent)),
            topLeft = Offset(tankLeft + tankW * 0.78f, tankTop + tankH * 0.08f),
            size = Size(if (mini) 2.dp.toPx() else 6.dp.toPx(), tankH * 0.52f),
            cornerRadius = CornerRadius(6f, 6f)
        )
    }

    // Crisp outer monolith frame
    drawPath(
        tankPath,
        brush = Brush.verticalGradient(
            listOf(
                if (isDark) Color.White.copy(alpha = 0.40f) else Color(0xFF0F172A).copy(alpha = 0.24f),
                accentA.copy(alpha = 0.55f)
            )
        ),
        style = Stroke(width = if (mini) 1.3.dp.toPx() else 2.2.dp.toPx())
    )
}

/**
 * Unique non-circle clock 3: Panoramic Solar Horizon card with moving sun arc & layered ridges (1450 XP).
 */
@Composable
private fun SolarHorizonClockView(
    timer: TimerUiState,
    accentA: Color,
    accentB: Color,
    arcFraction: Float,
    statusText: String,
    subjectName: String?,
    dialSize: Dp,
    isFullscreen: Boolean,
    pulseState: androidx.compose.runtime.State<Float>
) {
    val colors = StudyFlowTheme.colors
    val cardW = dialSize * 0.98f
    val cardH = dialSize * if (isFullscreen) 0.78f else 0.78f
    val shape = RoundedCornerShape(26.dp)

    Column(
        modifier = Modifier
            .size(width = cardW, height = cardH)
            .clip(shape)
            .background(
                if (colors.isDark) Color(0xFF0B1221).copy(alpha = 0.86f)
                else Color.White.copy(alpha = 0.88f)
            )
            .border(
                1.4.dp,
                if (colors.isDark) accentB.copy(alpha = 0.34f) else Color(0xFF0F172A).copy(alpha = 0.14f),
                shape
            ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Panoramic sky + sun arc + layered mountain ridges
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.56f)
        ) {
            drawSolarHorizonScene(
                w = size.width,
                h = size.height,
                progress = arcFraction.coerceIn(0f, 1f),
                pulse = pulseState.value,
                isDark = colors.isDark,
                accentA = accentA,
                accentB = accentB,
                mini = false
            )
        }

        // Crisp lower chamber with oversized editorial readout + horizontal progress ruler
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.44f)
                .padding(horizontal = 18.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = subjectName?.takeIf { it.isNotBlank() } ?: statusText,
                    color = accentA,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${(arcFraction * 100f).roundToInt().coerceIn(0, 100)}%",
                    color = colors.textSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Text(
                text = timer.formattedClock,
                style = timer.clockFont.toClockTextStyle(
                    fontSize = if (isFullscreen) 48.sp else 40.sp,
                    color = colors.textPrimary
                ).copy(fontWeight = FontWeight.Black),
                maxLines = 1
            )

            // Graduated horizontal progress ruler
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
            ) {
                val y = size.height / 2f
                val trackColor = if (colors.isDark) Color.White.copy(alpha = 0.16f) else Color(0xFF0F172A).copy(alpha = 0.12f)
                drawLine(
                    color = trackColor,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 4.dp.toPx(),
                    cap = StrokeCap.Round
                )
                val fillW = (size.width * arcFraction.coerceIn(0f, 1f)).coerceAtLeast(4f)
                drawLine(
                    brush = Brush.horizontalGradient(listOf(accentA, accentB)),
                    start = Offset(0f, y),
                    end = Offset(fillW, y),
                    strokeWidth = 4.dp.toPx(),
                    cap = StrokeCap.Round
                )
                for (i in 0..4) {
                    val tx = size.width * (i / 4f)
                    drawLine(
                        color = trackColor.copy(alpha = 0.7f),
                        start = Offset(tx, y - 5.dp.toPx()),
                        end = Offset(tx, y + 5.dp.toPx()),
                        strokeWidth = 1.dp.toPx()
                    )
                }
                drawCircle(color = accentB.copy(alpha = 0.35f), radius = 7.dp.toPx(), center = Offset(fillW, y))
                drawCircle(color = Color.White, radius = 3.2.dp.toPx(), center = Offset(fillW, y))
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawSolarHorizonScene(
    w: Float,
    h: Float,
    progress: Float,
    pulse: Float,
    isDark: Boolean,
    accentA: Color,
    accentB: Color,
    mini: Boolean
) {
    // Atmospheric sky gradient
    drawRect(
        brush = Brush.verticalGradient(
            if (isDark) listOf(Color(0xFF0F172A), Color(0xFF1E293B), accentB.copy(alpha = 0.34f))
            else listOf(Color(0xFFDBEAFE), Color(0xFFFEF3C7), accentB.copy(alpha = 0.35f))
        ),
        size = Size(w, h)
    )

    // Delicate stars on dark themes
    if (isDark && !mini) {
        val stars = listOf(0.14f to 0.22f, 0.28f to 0.14f, 0.74f to 0.18f, 0.86f to 0.28f, 0.50f to 0.12f)
        stars.forEach { (sx, sy) ->
            drawCircle(
                color = Color.White.copy(alpha = 0.42f + 0.25f * pulse),
                radius = 1.5.dp.toPx(),
                center = Offset(w * sx, h * sy)
            )
        }
    }

    // Arched solar trajectory across sky
    val horizonY = h * 0.76f
    val arcMarginX = w * 0.12f
    val arcSpan = w - arcMarginX * 2f
    val peakRise = h * 0.52f
    val dashPath = Path().apply {
        moveTo(arcMarginX, horizonY)
        quadraticTo(w / 2f, horizonY - peakRise * 1.42f, arcMarginX + arcSpan, horizonY)
    }
    drawPath(
        dashPath,
        color = if (isDark) Color.White.copy(alpha = 0.24f) else Color(0xFF0F172A).copy(alpha = 0.18f),
        style = Stroke(
            width = if (mini) 1.dp.toPx() else 1.6.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(if (mini) 4f else 10f, if (mini) 3f else 8f))
        )
    )

    // Sun position along quadratic Bézier orbit curve
    val t = progress.coerceIn(0f, 1f)
    val oneMinusT = 1f - t
    val p0x = arcMarginX
    val p0y = horizonY
    val p1x = w / 2f
    val p1y = horizonY - peakRise * 1.42f
    val p2x = arcMarginX + arcSpan
    val p2y = horizonY
    val sunX = oneMinusT * oneMinusT * p0x + 2f * oneMinusT * t * p1x + t * t * p2x
    val sunY = oneMinusT * oneMinusT * p0y + 2f * oneMinusT * t * p1y + t * t * p2y

    drawCircle(
        brush = Brush.radialGradient(
            listOf(Color(0xFFFDE68A).copy(alpha = 0.65f), accentB.copy(alpha = 0.20f), Color.Transparent),
            center = Offset(sunX, sunY),
            radius = if (mini) h * 0.34f else 28.dp.toPx() + 6.dp.toPx() * pulse
        ),
        radius = if (mini) h * 0.34f else 28.dp.toPx() + 6.dp.toPx() * pulse,
        center = Offset(sunX, sunY)
    )
    drawCircle(
        color = Color(0xFFFDE68A),
        radius = if (mini) 4.dp.toPx() else 9.dp.toPx(),
        center = Offset(sunX, sunY)
    )
    drawCircle(
        color = Color.White,
        radius = if (mini) 2.dp.toPx() else 4.2.dp.toPx(),
        center = Offset(sunX, sunY)
    )

    // Layered architectural mountain ridges
    val backRidge = Path().apply {
        moveTo(0f, h)
        lineTo(0f, horizonY + h * 0.04f)
        lineTo(w * 0.22f, horizonY - h * 0.14f)
        lineTo(w * 0.44f, horizonY + h * 0.02f)
        lineTo(w * 0.68f, horizonY - h * 0.20f)
        lineTo(w * 0.88f, horizonY + h * 0.01f)
        lineTo(w, horizonY - h * 0.06f)
        lineTo(w, h)
        close()
    }
    drawPath(
        backRidge,
        color = if (isDark) Color(0xFF1E293B).copy(alpha = 0.90f) else accentA.copy(alpha = 0.26f)
    )

    val frontRidge = Path().apply {
        moveTo(0f, h)
        lineTo(0f, horizonY + h * 0.08f)
        lineTo(w * 0.32f, horizonY - h * 0.06f)
        lineTo(w * 0.56f, horizonY + h * 0.10f)
        lineTo(w * 0.82f, horizonY - h * 0.04f)
        lineTo(w, horizonY + h * 0.12f)
        lineTo(w, h)
        close()
    }
    drawPath(
        frontRidge,
        color = if (isDark) Color(0xFF0F172A) else accentA.copy(alpha = 0.46f)
    )

    // Warm horizon rim hairline
    drawLine(
        brush = Brush.horizontalGradient(listOf(Color.Transparent, accentB.copy(alpha = 0.72f), Color.Transparent)),
        start = Offset(0f, h - 1f),
        end = Offset(w, h - 1f),
        strokeWidth = if (mini) 1.dp.toPx() else 1.8.dp.toPx()
    )
}

private fun offsetToAngleDeg(offset: Offset, cx: Float, cy: Float): Float {
    val angleRad = atan2((offset.y - cy).toDouble(), (offset.x - cx).toDouble())
    // Convert so 12 o'clock (-PI/2) is 0 and goes clockwise 0..360
    var deg = Math.toDegrees(angleRad) + 90.0
    if (deg < 0.0) deg += 360.0
    return deg.toFloat().coerceIn(0f, 360f)
}

private fun angleDegToMinutes(deg: Float, minMin: Int, maxMin: Int): Int {
    val fraction = (deg / 360f).coerceIn(0f, 1f)
    val raw = (fraction * maxMin).roundToInt()
    return raw.coerceIn(minMin, maxMin)
}

private fun offsetToMinutes(offset: Offset, cx: Float, cy: Float, minMin: Int, maxMin: Int): Int =
    angleDegToMinutes(offsetToAngleDeg(offset, cx, cy), minMin, maxMin)

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawDialKnob(
    cx: Float,
    cy: Float,
    radius: Float,
    arcFraction: Float,
    color: Color,
    mini: Boolean = false
) {
    val angleRad = (-90.0 + arcFraction * 360.0) * (PI / 180.0)
    val kx = cx + cos(angleRad).toFloat() * radius
    val ky = cy + sin(angleRad).toFloat() * radius
    val s = if (mini) 0.45f else 1f
    // Tinted drop shadow + jewel-toned outer halo (zero GPU blur)
    drawCircle(color = Color.Black.copy(alpha = if (mini) 0.12f else 0.18f), radius = (9.dp * s).toPx(), center = Offset(kx, ky + (2.dp * s).toPx()))
    drawCircle(color = color.copy(alpha = 0.28f), radius = (14.5.dp * s).toPx(), center = Offset(kx, ky))
    drawCircle(color = color, radius = (7.4.dp * s).toPx(), center = Offset(kx, ky))
    drawCircle(color = Color.White, radius = (3.4.dp * s).toPx(), center = Offset(kx, ky))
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
    showKnob: Boolean,
    mini: Boolean = false
) {
    val topLeft = Offset(cx - radius, cy - radius)
    val sz = Size(radius * 2f, radius * 2f)
    val boldStroke = if (mini) progressStroke * 1.15f else maxOf(progressStroke, 12.dp.toPx())

    // Ambient radial wash behind the arc
    if (radius > 0f) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(accentA.copy(alpha = 0.14f), Color.Transparent),
                center = Offset(cx, cy),
                radius = radius * 1.25f
            ),
            radius = radius * 1.25f,
            center = Offset(cx, cy)
        )
    }

    // Crisp segmented tick marks inside the ring
    if (!mini) {
        val tickOuter = radius - boldStroke * 0.95f
        for (i in 0 until 60) {
            val isMajor = i % 5 == 0
            val angle = (i * 6.0 - 90.0) * (PI / 180.0)
            val inner = tickOuter - (if (isMajor) 8.5.dp.toPx() else 4.dp.toPx())
            drawLine(
                color = if (isMajor) accentA.copy(alpha = 0.65f) else trackColor.copy(alpha = 0.42f),
                start = Offset(cx + cos(angle).toFloat() * inner, cy + sin(angle).toFloat() * inner),
                end = Offset(cx + cos(angle).toFloat() * tickOuter, cy + sin(angle).toFloat() * tickOuter),
                strokeWidth = if (isMajor) 2.2.dp.toPx() else 1.2.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }

    // Bold track ring
    drawArc(
        color = trackColor,
        startAngle = -90f,
        sweepAngle = 360f,
        useCenter = false,
        topLeft = topLeft,
        size = sz,
        style = Stroke(width = boldStroke * 0.72f, cap = StrokeCap.Round)
    )

    // Subtle tinted drop shadow beneath active arc for jewel-toned depth
    drawArc(
        color = Color.Black.copy(alpha = if (mini) 0.08f else 0.14f),
        startAngle = -90f,
        sweepAngle = arcFraction * 360f,
        useCenter = false,
        topLeft = Offset(topLeft.x, topLeft.y + (if (mini) 1.dp else 3.dp).toPx()),
        size = sz,
        style = Stroke(width = boldStroke * 1.05f, cap = StrokeCap.Round)
    )

    // Soft ambient glow halo behind active arc
    drawArc(
        brush = Brush.sweepGradient(listOf(accentA.copy(alpha = 0.28f), accentB.copy(alpha = 0.28f), accentA.copy(alpha = 0.28f)), Offset(cx, cy)),
        startAngle = -90f,
        sweepAngle = arcFraction * 360f,
        useCenter = false,
        topLeft = topLeft,
        size = sz,
        style = Stroke(width = boldStroke * 2.1f, cap = StrokeCap.Round)
    )

    // Bold 12dp+ sweep-gradient progress arc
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
        style = Stroke(width = boldStroke, cap = StrokeCap.Round)
    )

    // Crisp jewel specular highlight ribbon along the inner edge of active arc
    drawArc(
        color = Color.White.copy(alpha = 0.34f),
        startAngle = -90f,
        sweepAngle = arcFraction * 360f,
        useCenter = false,
        topLeft = topLeft,
        size = sz,
        style = Stroke(width = boldStroke * 0.22f, cap = StrokeCap.Round)
    )

    if (showKnob) {
        drawDialKnob(cx, cy, radius, arcFraction, accentA, mini = mini)
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawNeonGlowRing(
    cx: Float,
    cy: Float,
    radius: Float,
    arcFraction: Float,
    trackColor: Color,
    accentA: Color,
    accentB: Color,
    trackStroke: Float,
    progressStroke: Float,
    pulse: Float,
    mini: Boolean = false
) {
    val topLeft = Offset(cx - radius, cy - radius)
    val sz = Size(radius * 2f, radius * 2f)
    val core = if (mini) progressStroke * 1.1f else maxOf(progressStroke, 10.5.dp.toPx())
    if (radius > 0f) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(accentB.copy(alpha = 0.14f + 0.08f * pulse), Color.Transparent),
                center = Offset(cx, cy),
                radius = radius * 1.18f
            ),
            radius = radius * 1.18f,
            center = Offset(cx, cy)
        )
    }
    drawCircle(color = trackColor, radius = radius, center = Offset(cx, cy), style = Stroke(core * 0.6f))
    // Multi-pass neon bloom halo (outer wide soft + mid saturated + crisp bright core)
    drawArc(
        color = accentA.copy(alpha = 0.18f + 0.10f * pulse),
        startAngle = -90f,
        sweepAngle = arcFraction * 360f,
        useCenter = false,
        topLeft = topLeft,
        size = sz,
        style = Stroke(width = core * 2.7f, cap = StrokeCap.Round)
    )
    drawArc(
        color = accentB.copy(alpha = 0.36f + 0.10f * (1f - pulse)),
        startAngle = -90f,
        sweepAngle = arcFraction * 360f,
        useCenter = false,
        topLeft = topLeft,
        size = sz,
        style = Stroke(width = core * 1.65f, cap = StrokeCap.Round)
    )
    drawArc(
        brush = Brush.sweepGradient(listOf(accentA, accentB, accentA), Offset(cx, cy)),
        startAngle = -90f,
        sweepAngle = arcFraction * 360f,
        useCenter = false,
        topLeft = topLeft,
        size = sz,
        style = Stroke(width = core, cap = StrokeCap.Round)
    )
    drawArc(
        color = Color.White.copy(alpha = 0.62f),
        startAngle = -90f,
        sweepAngle = arcFraction * 360f,
        useCenter = false,
        topLeft = topLeft,
        size = sz,
        style = Stroke(width = core * 0.28f, cap = StrokeCap.Round)
    )
    drawDialKnob(cx, cy, radius, arcFraction, accentB, mini = mini)
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawMinimalRing(
    cx: Float,
    cy: Float,
    radius: Float,
    arcFraction: Float,
    trackColor: Color,
    accentA: Color,
    accentB: Color,
    trackStroke: Float,
    progressStroke: Float,
    showKnob: Boolean,
    mini: Boolean = false
) {
    val topLeft = Offset(cx - radius, cy - radius)
    val sz = Size(radius * 2f, radius * 2f)
    val boldStroke = if (mini) progressStroke * 1.15f else maxOf(progressStroke, 11.dp.toPx())
    drawArc(
        color = trackColor,
        startAngle = -90f,
        sweepAngle = 360f,
        useCenter = false,
        topLeft = topLeft,
        size = sz,
        style = Stroke(width = boldStroke * 0.68f, cap = StrokeCap.Round)
    )
    // Crisp cardinal watch markers (12, 3, 6, 9)
    val markerLen = if (mini) 3.dp.toPx() else 9.dp.toPx()
    val markerOuter = radius - boldStroke * 0.9f
    for (q in 0 until 4) {
        val rad = (q * 90.0 - 90.0) * (PI / 180.0)
        val inner = markerOuter - markerLen
        drawLine(
            color = accentA.copy(alpha = 0.85f),
            start = Offset(cx + cos(rad).toFloat() * inner, cy + sin(rad).toFloat() * inner),
            end = Offset(cx + cos(rad).toFloat() * markerOuter, cy + sin(rad).toFloat() * markerOuter),
            strokeWidth = if (mini) 1.6.dp.toPx() else 3.2.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
    drawArc(
        color = accentA.copy(alpha = 0.18f),
        startAngle = -90f,
        sweepAngle = arcFraction * 360f,
        useCenter = false,
        topLeft = topLeft,
        size = sz,
        style = Stroke(width = boldStroke * 1.75f, cap = StrokeCap.Round)
    )
    drawArc(
        brush = Brush.sweepGradient(listOf(accentA, accentB, accentA), Offset(cx, cy)),
        startAngle = -90f,
        sweepAngle = arcFraction * 360f,
        useCenter = false,
        topLeft = topLeft,
        size = sz,
        style = Stroke(width = boldStroke, cap = StrokeCap.Round)
    )
    if (showKnob) {
        drawDialKnob(cx, cy, radius, arcFraction, accentA, mini = mini)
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
    accentB: Color,
    progressStroke: Float,
    mini: Boolean = false
) {
    val s = if (mini) 0.48f else 1f
    val topLeft = Offset(cx - radius, cy - radius)
    val sz = Size(radius * 2f, radius * 2f)

    // Bold outer progress ring framing
    drawCircle(color = trackColor, radius = radius, center = Offset(cx, cy), style = Stroke(width = progressStroke))
    drawArc(
        color = accentA.copy(alpha = 0.18f),
        startAngle = -90f,
        sweepAngle = progress * 360f,
        useCenter = false,
        topLeft = topLeft,
        size = sz,
        style = Stroke(width = progressStroke * 1.9f, cap = StrokeCap.Round)
    )
    drawArc(
        brush = Brush.sweepGradient(listOf(accentA, accentB, accentA), Offset(cx, cy)),
        startAngle = -90f,
        sweepAngle = progress * 360f,
        useCenter = false,
        topLeft = topLeft,
        size = sz,
        style = Stroke(width = progressStroke, cap = StrokeCap.Round)
    )

    val hgW = radius * 0.56f
    val hgH = radius * 0.66f
    val top = cy - hgH
    val bot = cy + hgH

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
    drawPath(upperPath, color = accentA.copy(alpha = 0.10f))
    drawPath(lowerPath, color = accentB.copy(alpha = 0.10f))

    // Remaining upper sand
    val remaining = (1f - progress).coerceIn(0f, 1f)
    val upperTop = cy - (cy - top) * remaining
    clipPath(upperPath) {
        drawRect(
            brush = Brush.verticalGradient(listOf(accentA.copy(alpha = 0.34f), accentB.copy(alpha = 0.22f))),
            topLeft = Offset(cx - hgW, upperTop),
            size = Size(hgW * 2f, cy - upperTop)
        )
    }

    // Accumulated lower sand
    val sandTop = bot - (bot - cy) * progress.coerceIn(0f, 1f)
    clipPath(lowerPath) {
        drawRect(
            brush = Brush.verticalGradient(listOf(accentA.copy(alpha = 0.36f), accentB.copy(alpha = 0.28f))),
            topLeft = Offset(cx - hgW, sandTop),
            size = Size(hgW * 2f, bot - sandTop)
        )
    }

    // Flowing sand particles
    if (isRunning) {
        val count = if (mini) 3 else 5
        for (i in 0 until count) {
            val yFrac = ((phase + i.toFloat() / count) % 1f)
            drawCircle(
                color = accentA.copy(alpha = 0.85f * (1f - yFrac * 0.5f)),
                radius = (2.6.dp * s).toPx(),
                center = Offset(cx + sin(yFrac * 12f + i) * (2.dp * s).toPx(), cy + yFrac * hgH * 0.88f)
            )
        }
    }

    // Crisp bold hourglass frame strokes
    drawPath(upperPath, color = accentA.copy(alpha = 0.55f), style = Stroke((2.6.dp * s).toPx(), cap = StrokeCap.Round))
    drawPath(lowerPath, color = accentB.copy(alpha = 0.55f), style = Stroke((2.6.dp * s).toPx(), cap = StrokeCap.Round))
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawPlanetOrbit(
    cx: Float,
    cy: Float,
    radius: Float,
    arcFraction: Float,
    phase: Float,
    trackColor: Color,
    accentA: Color,
    accentB: Color,
    progressStroke: Float,
    mini: Boolean = false
) {
    val s = if (mini) 0.48f else 1f
    val topLeft = Offset(cx - radius, cy - radius)
    val sz = Size(radius * 2f, radius * 2f)

    // Inner & outer concentric dashed orbit tracks
    val dash = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(if (mini) 5f else 12f, if (mini) 4f else 9f), 0f)
    drawCircle(color = trackColor.copy(alpha = 0.72f), radius = radius * 0.76f, center = Offset(cx, cy), style = Stroke((1.8.dp * s).toPx(), pathEffect = dash))
    drawCircle(color = trackColor, radius = radius, center = Offset(cx, cy), style = Stroke(width = progressStroke, pathEffect = dash))
    drawArc(
        color = accentB.copy(alpha = 0.22f),
        startAngle = -90f,
        sweepAngle = arcFraction * 360f,
        useCenter = false,
        topLeft = topLeft,
        size = sz,
        style = Stroke(width = progressStroke * 1.95f, cap = StrokeCap.Round)
    )
    drawArc(
        brush = Brush.sweepGradient(listOf(accentA, accentB, accentA), Offset(cx, cy)),
        startAngle = -90f,
        sweepAngle = arcFraction * 360f,
        useCenter = false,
        topLeft = topLeft,
        size = sz,
        style = Stroke(width = progressStroke, cap = StrokeCap.Round)
    )

    // Glowing central sun/time core aura
    if (radius > 0f) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(accentA.copy(alpha = 0.16f), Color.Transparent),
                center = Offset(cx, cy),
                radius = radius * 0.56f
            ),
            radius = radius * 0.56f,
            center = Offset(cx, cy)
        )
    }

    // Orbiting ringed planet on outer ring with luminous trail
    val pAngle = (phase * 2f * PI).toFloat()
    val pDeg = phase * 360f
    drawArc(
        color = accentB.copy(alpha = 0.55f),
        startAngle = pDeg - 42f,
        sweepAngle = 42f,
        useCenter = false,
        topLeft = topLeft,
        size = sz,
        style = Stroke(width = (3.4.dp * s).toPx(), cap = StrokeCap.Round)
    )
    val px = cx + cos(pAngle) * radius
    val py = cy + sin(pAngle) * radius
    drawCircle(color = accentB.copy(alpha = 0.34f), radius = (16.dp * s).toPx(), center = Offset(px, py))
    drawCircle(color = accentB, radius = (7.8.dp * s).toPx(), center = Offset(px, py))
    drawOval(
        color = Color.White.copy(alpha = 0.78f),
        topLeft = Offset(px - (12.dp * s).toPx(), py - (3.4.dp * s).toPx()),
        size = Size((24.dp * s).toPx(), (6.8.dp * s).toPx()),
        style = Stroke((1.5.dp * s).toPx())
    )

    // Secondary moon on inner orbit
    val mAngle = (-phase * 4f * PI).toFloat()
    val mx = cx + cos(mAngle) * radius * 0.76f
    val my = cy + sin(mAngle) * radius * 0.76f
    drawCircle(color = accentA.copy(alpha = 0.95f), radius = (4.4.dp * s).toPx(), center = Offset(mx, my))
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawLiquidWave(
    cx: Float,
    cy: Float,
    radius: Float,
    fillFraction: Float,
    arcFraction: Float,
    phase: Float,
    trackColor: Color,
    waveA: Color,
    waveB: Color,
    progressStroke: Float,
    mini: Boolean = false
) {
    val s = if (mini) 0.45f else 1f
    val topLeft = Offset(cx - radius, cy - radius)
    val sz = Size(radius * 2f, radius * 2f)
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
        val waveAmp = (8.dp * s).toPx()
        val shift = phase * 2f * PI.toFloat()
        val step = if (mini) 4f else 8f

        // Back translucent wave
        val pathBack = Path().apply {
            moveTo(cx - radius, cy + radius)
            lineTo(cx - radius, waterTop)
            var x = cx - radius
            while (x <= cx + radius + step) {
                val t = ((x - (cx - radius)) / (radius * 2f)) * 2f * PI.toFloat()
                val y = waterTop + sin(t + shift + 1.4f) * waveAmp
                lineTo(x, y)
                x += step
            }
            lineTo(cx + radius, cy + radius)
            close()
        }
        drawPath(pathBack, color = waveB.copy(alpha = 0.24f))

        // Front animated wave
        val pathFront = Path().apply {
            moveTo(cx - radius, cy + radius)
            lineTo(cx - radius, waterTop)
            var x = cx - radius
            while (x <= cx + radius + step) {
                val t = ((x - (cx - radius)) / (radius * 2f)) * 2f * PI.toFloat()
                val y = waterTop + sin(t * 1.15f - shift) * (waveAmp * 0.85f)
                lineTo(x, y)
                x += step
            }
            lineTo(cx + radius, cy + radius)
            close()
        }
        drawPath(
            pathFront,
            brush = Brush.verticalGradient(listOf(waveA.copy(alpha = 0.40f), waveB.copy(alpha = 0.30f)))
        )

        // Subtle floating micro-bubbles rising inside liquid sphere
        val bubbleCount = if (mini) 3 else 7
        for (i in 0 until bubbleCount) {
            val bPhase = ((phase * (0.7f + (i % 3) * 0.18f) + i * 0.19f) % 1f)
            val bx = cx + sin((i * 2.1f + bPhase * 5f).toDouble()).toFloat() * radius * (0.28f + (i % 2) * 0.24f)
            val by = (cy + radius) - (radius * 1.9f * fillFraction * bPhase)
            if (by >= waterTop) {
                drawCircle(
                    color = Color.White.copy(alpha = 0.36f * (1f - bPhase * 0.5f)),
                    radius = ((2f + (i % 3) * 1.4f).dp * s).toPx(),
                    center = Offset(bx, by)
                )
            }
        }
    }

    // Bold framing progress ring around the liquid vessel
    drawCircle(color = trackColor, radius = radius, center = Offset(cx, cy), style = Stroke(progressStroke))
    drawArc(
        color = waveA.copy(alpha = 0.18f),
        startAngle = -90f,
        sweepAngle = arcFraction * 360f,
        useCenter = false,
        topLeft = topLeft,
        size = sz,
        style = Stroke(width = progressStroke * 1.7f, cap = StrokeCap.Round)
    )
    drawArc(
        brush = Brush.sweepGradient(listOf(waveA, waveB, waveA), Offset(cx, cy)),
        startAngle = -90f,
        sweepAngle = arcFraction * 360f,
        useCenter = false,
        topLeft = topLeft,
        size = sz,
        style = Stroke(width = progressStroke, cap = StrokeCap.Round)
    )
    drawDialKnob(cx, cy, radius, arcFraction, waveA, mini = mini)
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawSunriseArc(
    cx: Float,
    cy: Float,
    radius: Float,
    arcFraction: Float,
    trackColor: Color,
    sunStart: Color,
    sunEnd: Color,
    progressStroke: Float,
    mini: Boolean = false
) {
    val s = if (mini) 0.45f else 1f
    val horizonY = cy + radius * 0.44f
    drawLine(
        brush = Brush.horizontalGradient(listOf(Color.Transparent, sunStart.copy(alpha = 0.65f), Color.Transparent)),
        start = Offset(cx - radius * 0.90f, horizonY),
        end = Offset(cx + radius * 0.90f, horizonY),
        strokeWidth = (2.4.dp * s).toPx(),
        cap = StrokeCap.Round
    )

    // Upper 180-degree bold sunrise arc
    val topLeft = Offset(cx - radius, cy - radius * 0.56f)
    val sz = Size(radius * 2f, radius * 2f)
    drawArc(
        color = trackColor,
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = topLeft,
        size = sz,
        style = Stroke(width = progressStroke, cap = StrokeCap.Round)
    )
    drawArc(
        color = sunStart.copy(alpha = 0.22f),
        startAngle = 180f,
        sweepAngle = arcFraction * 180f,
        useCenter = false,
        topLeft = topLeft,
        size = sz,
        style = Stroke(width = progressStroke * 1.9f, cap = StrokeCap.Round)
    )
    drawArc(
        brush = Brush.sweepGradient(listOf(sunStart, sunEnd, sunStart), Offset(cx, cy + radius * 0.44f)),
        startAngle = 180f,
        sweepAngle = arcFraction * 180f,
        useCenter = false,
        topLeft = topLeft,
        size = sz,
        style = Stroke(width = progressStroke, cap = StrokeCap.Round)
    )

    // Rising sun orb along the arc with warm sweeping gradient rays
    val orbAngle = (180.0 + arcFraction * 180.0) * (PI / 180.0)
    val ox = cx + cos(orbAngle).toFloat() * radius
    val oy = (cy - radius * 0.56f + radius) + sin(orbAngle).toFloat() * radius
    if (!mini) {
        for (r in 0 until 8) {
            val rayAngle = (r * 45.0) * (PI / 180.0)
            drawLine(
                color = sunStart.copy(alpha = 0.34f),
                start = Offset(ox + cos(rayAngle).toFloat() * 11.dp.toPx(), oy + sin(rayAngle).toFloat() * 11.dp.toPx()),
                end = Offset(ox + cos(rayAngle).toFloat() * 19.dp.toPx(), oy + sin(rayAngle).toFloat() * 19.dp.toPx()),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
    drawCircle(color = sunStart.copy(alpha = 0.36f), radius = (18.dp * s).toPx(), center = Offset(ox, oy))
    drawCircle(color = sunStart, radius = (8.2.dp * s).toPx(), center = Offset(ox, oy))
    drawCircle(color = Color.White, radius = (3.4.dp * s).toPx(), center = Offset(ox, oy))
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawBreathingPulse(
    cx: Float,
    cy: Float,
    radius: Float,
    arcFraction: Float,
    pulse: Float,
    trackColor: Color,
    accentA: Color,
    accentB: Color,
    progressStroke: Float,
    mini: Boolean = false
) {
    val s = if (mini) 0.45f else 1f
    val topLeft = Offset(cx - radius, cy - radius)
    val sz = Size(radius * 2f, radius * 2f)

    // Layered calm breathing concentric rings
    drawCircle(
        color = accentA.copy(alpha = 0.11f + 0.09f * (1f - pulse)),
        radius = radius * (0.72f + 0.18f * pulse),
        center = Offset(cx, cy)
    )
    drawCircle(
        color = accentB.copy(alpha = 0.12f + 0.08f * pulse),
        radius = radius * (0.84f + 0.13f * (1f - pulse)),
        center = Offset(cx, cy),
        style = Stroke(width = (2.6.dp * s).toPx())
    )
    drawCircle(color = trackColor, radius = radius, center = Offset(cx, cy), style = Stroke(progressStroke))
    drawArc(
        color = accentA.copy(alpha = 0.18f),
        startAngle = -90f,
        sweepAngle = arcFraction * 360f,
        useCenter = false,
        topLeft = topLeft,
        size = sz,
        style = Stroke(width = progressStroke * 1.9f, cap = StrokeCap.Round)
    )
    drawArc(
        brush = Brush.sweepGradient(listOf(accentA, accentB, accentA), Offset(cx, cy)),
        startAngle = -90f,
        sweepAngle = arcFraction * 360f,
        useCenter = false,
        topLeft = topLeft,
        size = sz,
        style = Stroke(width = progressStroke, cap = StrokeCap.Round)
    )
    drawDialKnob(cx, cy, radius, arcFraction, accentA, mini = mini)
}
