package com.mayank.studyflow.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Text
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Unified NEW StudyFlow vector logo (obsidian black rounded square, crisp white stopwatch
 * ring & 12 tick marks, red accent crown/arc/needle #F43F5E).
 */
@Composable
fun StudyFlowLogo(
    size: Dp = 36.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h * 0.54f
        val dialRadius = w * 0.35f
        val ringStroke = (w * 0.068f).coerceAtLeast(1.8f)

        val red = Color(0xFFF43F5E)
        val deepRed = Color(0xFFDE082C)
        val bgDark = Color(0xFF0B0B0F)

        // Obsidian black rounded badge backing (crisp on both dark & light themes)
        drawRoundRect(
            color = bgDark,
            topLeft = Offset.Zero,
            size = Size(w, h),
            cornerRadius = CornerRadius(w * 0.24f, w * 0.24f)
        )
        drawRoundRect(
            color = Color.White.copy(alpha = 0.14f),
            topLeft = Offset(0.5f, 0.5f),
            size = Size(w - 1f, h - 1f),
            cornerRadius = CornerRadius(w * 0.24f, w * 0.24f),
            style = Stroke(width = 1f)
        )

        // Red stopwatch crown stem + top button
        drawRect(
            color = deepRed,
            topLeft = Offset(cx - w * 0.045f, h * 0.105f),
            size = Size(w * 0.09f, h * 0.09f)
        )
        drawRoundRect(
            color = red,
            topLeft = Offset(cx - w * 0.095f, h * 0.065f),
            size = Size(w * 0.19f, h * 0.062f),
            cornerRadius = CornerRadius(w * 0.028f, w * 0.028f)
        )

        // Inner dark dial face
        drawCircle(
            color = Color(0xFF14151B),
            radius = dialRadius,
            center = Offset(cx, cy)
        )

        // White outer watch ring
        drawCircle(
            color = Color.White,
            radius = dialRadius,
            center = Offset(cx, cy),
            style = Stroke(width = ringStroke)
        )

        // Crimson progress arc accent on upper-right quadrant
        drawArc(
            color = red,
            startAngle = -85f,
            sweepAngle = 82f,
            useCenter = false,
            topLeft = Offset(cx - dialRadius + ringStroke * 0.9f, cy - dialRadius + ringStroke * 0.9f),
            size = Size(
                (dialRadius - ringStroke * 0.9f) * 2f,
                (dialRadius - ringStroke * 0.9f) * 2f
            ),
            style = Stroke(width = ringStroke * 0.72f, cap = StrokeCap.Butt)
        )

        // 12 crisp white tick marks
        val tickInner = dialRadius * 0.72f
        val tickOuter = dialRadius * 0.84f
        for (i in 0 until 12) {
            val angleRad = (i * 30.0 - 90.0) * (PI / 180.0)
            val isCardinal = i % 3 == 0
            val start = Offset(
                x = cx + cos(angleRad).toFloat() * (if (isCardinal) tickInner * 0.94f else tickInner),
                y = cy + sin(angleRad).toFloat() * (if (isCardinal) tickInner * 0.94f else tickInner)
            )
            val end = Offset(
                x = cx + cos(angleRad).toFloat() * tickOuter,
                y = cy + sin(angleRad).toFloat() * tickOuter
            )
            drawLine(
                color = Color.White.copy(alpha = if (isCardinal) 1f else 0.82f),
                start = start,
                end = end,
                strokeWidth = if (isCardinal) ringStroke * 0.56f else ringStroke * 0.34f,
                cap = StrokeCap.Round
            )
        }

        // Hour hand (white)
        drawLine(
            color = Color.White,
            start = Offset(cx, cy),
            end = Offset(cx - dialRadius * 0.36f, cy - dialRadius * 0.25f),
            strokeWidth = ringStroke * 0.62f,
            cap = StrokeCap.Round
        )

        // Minute hand (white)
        drawLine(
            color = Color.White,
            start = Offset(cx, cy),
            end = Offset(cx + dialRadius * 0.44f, cy - dialRadius * 0.44f),
            strokeWidth = ringStroke * 0.5f,
            cap = StrokeCap.Round
        )

        // Crimson needle
        drawLine(
            color = red,
            start = Offset(cx, cy),
            end = Offset(cx - dialRadius * 0.38f, cy + dialRadius * 0.48f),
            strokeWidth = ringStroke * 0.34f,
            cap = StrokeCap.Round
        )

        // Center cap
        drawCircle(color = Color.White, radius = ringStroke * 0.72f, center = Offset(cx, cy))
        drawCircle(color = bgDark, radius = ringStroke * 0.32f, center = Offset(cx, cy))
    }
}

/**
 * Unified StudyFlow wordmark: "Study" in crisp white (or provided studyColor) + "Flow" in crimson #F43F5E.
 */
@Composable
fun StudyFlowWordmark(
    fontSize: TextUnit = 18.sp,
    studyColor: Color = Color.White,
    flowColor: Color = Color(0xFFF43F5E),
    modifier: Modifier = Modifier
) {
    Text(
        text = buildAnnotatedString {
            withStyle(SpanStyle(color = studyColor, fontWeight = FontWeight.ExtraBold)) {
                append("Study")
            }
            withStyle(SpanStyle(color = flowColor, fontWeight = FontWeight.ExtraBold)) {
                append("Flow")
            }
        },
        fontSize = fontSize,
        letterSpacing = (-0.5).sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}
