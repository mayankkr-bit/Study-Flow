package com.mayank.studyflow.ui.components

import androidx.compose.animation.core.Animatable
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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mayank.studyflow.ui.theme.LocalAnimationsActive
import com.mayank.studyflow.ui.theme.StudyFlowTheme
import java.util.Calendar
import kotlin.math.roundToInt

/**
 * Living Time-of-Day Ambient Canvas:
 * Ultra-subtle slow-breathing radial glow behind the top header that shifts gracefully
 * with the device clock:
 * - Dawn Rose (5-8 AM)
 * - Crisp Morning (8-12 PM)
 * - Calm Neutral (12-5 PM)
 * - Sunset Crimson (5-8 PM)
 * - Midnight Aurora (8 PM-5 AM)
 */
@Composable
fun TimeOfDayAmbientGlow(
    modifier: Modifier = Modifier,
    height: Dp = 210.dp
) {
    val c = StudyFlowTheme.colors
    val hour = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }

    val (tintA, tintB) = remember(hour, c.accentStart) {
        when (hour) {
            in 5..7 -> Color(0xFFFB7185) to Color(0xFFFDA4AF)       // Dawn Rose
            in 8..11 -> Color(0xFF38BDF8) to Color(0xFF7DD3FC)      // Crisp Morning
            in 12..16 -> c.accentStart to c.accentEnd               // Calm Neutral (theme accent)
            in 17..19 -> Color(0xFFE11D48) to Color(0xFFF97316)     // Sunset Crimson
            else -> Color(0xFF6366F1) to Color(0xFF14B8A6)          // Midnight Aurora
        }
    }

    val animationsActive = LocalAnimationsActive.current
    val breathe: Float
    val driftX: Float
    if (animationsActive) {
        val infinite = rememberInfiniteTransition(label = "ambientGlow")
        breathe = infinite.animateFloat(
            initialValue = 0.86f,
            targetValue = 1.12f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 7200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "ambientBreathe"
        ).value
        driftX = infinite.animateFloat(
            initialValue = -0.08f,
            targetValue = 0.08f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 11000, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "ambientDrift"
        ).value
    } else {
        breathe = 1f
        driftX = 0f
    }

    val baseAlpha = if (c.isLight) 0.10f else 0.19f

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
    ) {
        val w = size.width
        val h = size.height
        val cx = w * (0.5f + driftX)
        val cy = h * 0.18f
        val r = w * 0.68f * breathe

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    tintA.copy(alpha = baseAlpha),
                    tintB.copy(alpha = baseAlpha * 0.45f),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = r
            ),
            radius = r,
            center = Offset(cx, cy)
        )
    }
}

enum class EmptyStateKind {
    TASKS,
    PLAN,
    CALENDAR,
    INSIGHTS,
    SCHEDULES
}

/**
 * Minimalist custom Compose Canvas line-art empty state with a crisp 1-line action button.
 */
@Composable
fun MinimalEmptyStateArt(
    kind: EmptyStateKind,
    title: String,
    subtitle: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val c = StudyFlowTheme.colors
    val bob = if (LocalAnimationsActive.current) {
        val infinite = rememberInfiniteTransition(label = "emptyFloat")
        infinite.animateFloat(
            initialValue = -3f,
            targetValue = 3f,
            animationSpec = infiniteRepeatable(
                animation = tween(2800, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "emptyBob"
        ).value
    } else {
        0f
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(c.cardSurface)
            .border(1.dp, c.cardBorder, RoundedCornerShape(22.dp))
            .padding(horizontal = 24.dp, vertical = 26.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Canvas(modifier = Modifier.size(72.dp)) {
            val w = size.width
            val h = size.height
            val oy = bob.dp.toPx() * 0.45f
            val stroke = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
            val muted = c.textMuted.copy(alpha = 0.45f)
            val accent = c.accentStart

            // Soft backdrop glow
            drawCircle(
                color = accent.copy(alpha = if (c.isLight) 0.08f else 0.14f),
                radius = w * 0.44f,
                center = Offset(w * 0.5f, h * 0.5f + oy)
            )

            when (kind) {
                EmptyStateKind.TASKS -> {
                    drawRoundRect(
                        color = muted,
                        topLeft = Offset(w * 0.22f, h * 0.18f + oy),
                        size = Size(w * 0.56f, h * 0.64f),
                        cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
                        style = stroke
                    )
                    val check = Path().apply {
                        moveTo(w * 0.36f, h * 0.46f + oy)
                        lineTo(w * 0.45f, h * 0.55f + oy)
                        lineTo(w * 0.63f, h * 0.37f + oy)
                    }
                    drawPath(check, color = accent, style = stroke)
                    drawLine(muted, Offset(w * 0.36f, h * 0.67f + oy), Offset(w * 0.64f, h * 0.67f + oy), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
                }
                EmptyStateKind.PLAN -> {
                    drawLine(muted, Offset(w * 0.22f, h * 0.72f + oy), Offset(w * 0.78f, h * 0.72f + oy), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
                    drawRoundRect(accent.copy(alpha = 0.85f), Offset(w * 0.25f, h * 0.45f + oy), Size(w * 0.14f, h * 0.22f), CornerRadius(4.dp.toPx()), style = stroke)
                    drawRoundRect(muted, Offset(w * 0.44f, h * 0.31f + oy), Size(w * 0.14f, h * 0.36f), CornerRadius(4.dp.toPx()), style = stroke)
                    drawRoundRect(accent, Offset(w * 0.63f, h * 0.22f + oy), Size(w * 0.14f, h * 0.45f), CornerRadius(4.dp.toPx()), style = stroke)
                }
                EmptyStateKind.CALENDAR -> {
                    drawRoundRect(muted, Offset(w * 0.18f, h * 0.24f + oy), Size(w * 0.64f, h * 0.54f), CornerRadius(10.dp.toPx()), style = stroke)
                    drawLine(muted, Offset(w * 0.18f, h * 0.40f + oy), Offset(w * 0.82f, h * 0.40f + oy), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
                    drawLine(accent, Offset(w * 0.35f, h * 0.16f + oy), Offset(w * 0.35f, h * 0.28f + oy), strokeWidth = 2.4.dp.toPx(), cap = StrokeCap.Round)
                    drawLine(accent, Offset(w * 0.65f, h * 0.16f + oy), Offset(w * 0.65f, h * 0.28f + oy), strokeWidth = 2.4.dp.toPx(), cap = StrokeCap.Round)
                    drawCircle(accent, radius = 4.dp.toPx(), center = Offset(w * 0.5f, h * 0.59f + oy))
                }
                EmptyStateKind.INSIGHTS -> {
                    val line = Path().apply {
                        moveTo(w * 0.16f, h * 0.64f + oy)
                        lineTo(w * 0.36f, h * 0.48f + oy)
                        lineTo(w * 0.54f, h * 0.58f + oy)
                        lineTo(w * 0.78f, h * 0.28f + oy)
                    }
                    drawPath(line, color = accent, style = stroke)
                    drawCircle(accent, radius = 3.5.dp.toPx(), center = Offset(w * 0.78f, h * 0.28f + oy))
                    drawLine(muted, Offset(w * 0.16f, h * 0.74f + oy), Offset(w * 0.82f, h * 0.74f + oy), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
                }
                EmptyStateKind.SCHEDULES -> {
                    drawCircle(muted, radius = w * 0.28f, center = Offset(w * 0.5f, h * 0.5f + oy), style = stroke)
                    drawLine(accent, Offset(w * 0.5f, h * 0.5f + oy), Offset(w * 0.5f, h * 0.34f + oy), strokeWidth = 2.4.dp.toPx(), cap = StrokeCap.Round)
                    drawLine(accent, Offset(w * 0.5f, h * 0.5f + oy), Offset(w * 0.64f, h * 0.55f + oy), strokeWidth = 2.4.dp.toPx(), cap = StrokeCap.Round)
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = title,
            color = c.textPrimary,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        if (!subtitle.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                color = c.textMuted,
                fontSize = 12.5.sp,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (!actionLabel.isNullOrBlank() && onAction != null) {
            Spacer(modifier = Modifier.height(14.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(c.accentStart.copy(alpha = if (c.isLight) 0.10f else 0.20f))
                    .border(1.dp, c.accentStart.copy(alpha = 0.30f), RoundedCornerShape(12.dp))
                    .clickable(onClick = onAction)
                    .padding(horizontal = 16.dp, vertical = 9.dp)
            ) {
                Text(
                    text = actionLabel,
                    color = c.accentStart,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Periodic diagonal metallic shine sweep for unlocked Trophy cards and the Student ID Card.
 * Uses pure Canvas (never Modifier.blur) so 60fps scrolling stays silky smooth.
 */
@Composable
fun MetallicShimmerSweep(
    modifier: Modifier = Modifier,
    periodMs: Int = 4600,
    alpha: Float = 0.22f
) {
    val progress = if (LocalAnimationsActive.current) {
        val infinite = rememberInfiniteTransition(label = "metallicSweep")
        infinite.animateFloat(
            initialValue = -0.5f,
            targetValue = 2.4f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = periodMs, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "sweepPos"
        ).value
    } else {
        -1f
    }

    Canvas(modifier = modifier) {
        if (progress in -0.4f..1.4f) {
            val x = size.width * progress
            val band = size.width * 0.26f
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = alpha),
                        Color.Transparent
                    ),
                    start = Offset(x - band, 0f),
                    end = Offset(x + band, size.height)
                )
            )
        }
    }
}

/**
 * Smooth animated integer roll-up display for hero stats on Insights.
 */
@Composable
fun AnimatedRollUpText(
    targetValue: Int,
    formatter: (Int) -> String,
    color: Color,
    fontSize: TextUnit,
    fontWeight: FontWeight = FontWeight.ExtraBold,
    modifier: Modifier = Modifier,
    durationMs: Int = 720
) {
    val anim = remember { Animatable(0f) }
    LaunchedEffect(targetValue) {
        anim.animateTo(
            targetValue = targetValue.toFloat(),
            animationSpec = tween(durationMillis = durationMs, easing = FastOutSlowInEasing)
        )
    }
    Text(
        text = formatter(anim.value.roundToInt()),
        color = color,
        fontSize = fontSize,
        fontWeight = fontWeight,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}
